package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Customer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class NmbCustomerLookupRepository {
    private static final String ACCOUNT = "ACCOUNT";
    private static final String PHONE = "PHONE";
    private static final String IDENTIFICATION = "IDENTIFICATION";
    private static final String TEXT_ARRAY_TYPE = "text";
    private static final String INTEGER_ARRAY_TYPE = "integer";
    private static final String LOCK_SQL = """
            WITH input(key_type, key_value) AS (
                SELECT * FROM unnest(?::text[], ?::text[])
            )
            SELECT pg_advisory_xact_lock(
                hashtextextended(key_type || ':' || key_value, 0)
            )
            FROM (
                SELECT DISTINCT key_type, key_value FROM input
            ) distinct_keys
            ORDER BY key_type, key_value
            """;
    private static final String BATCH_MATCH_SQL = """
            WITH input(row_index, key_type, key_value) AS (
                SELECT * FROM unnest(?::int[], ?::text[], ?::text[])
            ),
            matches AS (
                SELECT i.row_index, i.key_type, a.customer_id
                FROM input i
                JOIN customersdb.customer_accounts a
                  ON i.key_type = 'ACCOUNT'
                 AND a.account_number = i.key_value
                 AND a.deleted_at IS NULL
                WHERE a.customer_id IS NOT NULL

                UNION ALL

                SELECT i.row_index, i.key_type, p.customer_id
                FROM input i
                JOIN customersdb.phone_numbers p
                  ON i.key_type = 'PHONE'
                 AND p.number = i.key_value
                WHERE p.customer_id IS NOT NULL

                UNION ALL

                SELECT i.row_index, i.key_type, ci.customer_id
                FROM input i
                JOIN customersdb.customer_identifications ci
                  ON i.key_type = 'IDENTIFICATION'
                 AND ci.id_number = i.key_value
                WHERE ci.customer_id IS NOT NULL
            ),
            primary_phones AS (
                SELECT DISTINCT ON (p.customer_id) p.customer_id, p.number
                FROM customersdb.phone_numbers p
                JOIN (
                    SELECT DISTINCT customer_id FROM matches
                ) matched ON matched.customer_id = p.customer_id
                WHERE p.phone_type = 'PRIMARY'
                ORDER BY p.customer_id, p.id DESC
            )
            SELECT DISTINCT m.row_index, m.key_type, m.customer_id, pp.number AS primary_phone
            FROM matches m
            LEFT JOIN primary_phones pp ON pp.customer_id = m.customer_id
            ORDER BY m.row_index, m.key_type, m.customer_id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final CustomerRepository customerRepository;

    public NmbCustomerLookupRepository(
            JdbcTemplate jdbcTemplate,
            CustomerRepository customerRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.customerRepository = customerRepository;
    }

    public Lookup find(
            List<String> accountNumbers,
            List<String> phoneNumbers,
            List<String> identificationNumbers) {
        return findAll(List.of(new LookupCriteria(accountNumbers, phoneNumbers, identificationNumbers))).get(0);
    }

    public List<Lookup> findAll(List<LookupCriteria> criteria) {
        List<Lookup> lookups = new ArrayList<>(
                Collections.nCopies(criteria.size(), Lookup.unmatched(false, false)));
        List<IndexedKey> keys = indexedKeys(criteria);
        if (keys.isEmpty()) {
            return lookups;
        }

        List<IndexedMatch> matches = findIndexedMatches(keys);
        Map<Long, Customer> customers = findCustomers(matches);
        matches.stream()
                .collect(Collectors.groupingBy(IndexedMatch::index))
                .forEach((index, indexedMatches) -> lookups.set(
                        index,
                        resolve(toMatches(indexedMatches), customers)));
        return lookups;
    }

    public void lockAll(
            List<String> accountNumbers,
            List<String> phoneNumbers,
            List<String> identificationNumbers) {
        List<Key> keys = keys(accountNumbers, phoneNumbers, identificationNumbers);
        if (keys.isEmpty()) {
            return;
        }
        lock(keys);
    }

    private void lock(List<Key> keys) {
        jdbcTemplate.query(
                LOCK_SQL,
                statement -> bindKeys(statement, keys),
                resultSet -> {
                    while (resultSet.next()) {
                        // Acquire every sorted transaction lock.
                    }
                    return null;
                });
    }

    private List<IndexedMatch> findIndexedMatches(List<IndexedKey> keys) {
        return jdbcTemplate.query(
                BATCH_MATCH_SQL,
                statement -> bindIndexedKeys(statement, keys),
                (resultSet, row) -> new IndexedMatch(
                        resultSet.getInt("row_index"),
                        resultSet.getString("key_type"),
                        resultSet.getLong("customer_id"),
                        resultSet.getString("primary_phone")));
    }

    private static void bindKeys(
            PreparedStatement statement,
            List<Key> keys) throws SQLException {
        Connection connection = statement.getConnection();
        statement.setArray(1, connection.createArrayOf(TEXT_ARRAY_TYPE, column(keys, Key::type)));
        statement.setArray(2, connection.createArrayOf(TEXT_ARRAY_TYPE, column(keys, Key::value)));
    }

    private static void bindIndexedKeys(
            PreparedStatement statement,
            List<IndexedKey> keys) throws SQLException {
        Connection connection = statement.getConnection();
        statement.setArray(1, connection.createArrayOf(INTEGER_ARRAY_TYPE, column(keys, IndexedKey::index)));
        statement.setArray(2, connection.createArrayOf(TEXT_ARRAY_TYPE, column(keys, IndexedKey::type)));
        statement.setArray(3, connection.createArrayOf(TEXT_ARRAY_TYPE, column(keys, IndexedKey::value)));
    }

    private static <T> Object[] column(List<T> keys, Function<T, Object> accessor) {
        return keys.stream().map(accessor).toArray();
    }

    private Lookup resolve(List<Match> matches, Map<Long, Customer> customers) {
        Set<Long> accountIds = customerIds(matches, ACCOUNT);
        Set<Long> phoneIds = customerIds(matches, PHONE);
        Set<Long> identificationIds = customerIds(matches, IDENTIFICATION);
        ResolvedMatch resolvedMatch = resolveCustomerId(accountIds, phoneIds, identificationIds);
        if (resolvedMatch.lookup() != null) {
            return resolvedMatch.lookup();
        }

        Customer customer = customers.get(resolvedMatch.customerId());
        if (customer == null) {
            throw new IllegalStateException("Resolved NMB customer does not exist: " + resolvedMatch.customerId());
        }
        return matchedLookup(matches, customer, resolvedMatch.matchType());
    }

    private ResolvedMatch resolveCustomerId(
            Set<Long> accountIds,
            Set<Long> phoneIds,
            Set<Long> identificationIds) {
        Set<Long> resolvedIds = new LinkedHashSet<>(phoneIds);
        resolvedIds.retainAll(identificationIds);

        Long customerId;
        MatchType matchType;
        if (accountIds.size() == 1) {
            customerId = accountIds.iterator().next();
            matchType = MatchType.ACCOUNT;
        } else if (accountIds.size() > 1) {
            resolvedIds.retainAll(accountIds);
            if (resolvedIds.size() == 1) {
                customerId = resolvedIds.iterator().next();
            } else {
                // Technical debt: clean up duplicate account ownership and enforce database uniqueness.
                customerId = accountIds.stream().min(Long::compareTo).orElseThrow();
            }
            matchType = MatchType.ACCOUNT;
        } else if (resolvedIds.size() == 1) {
            customerId = resolvedIds.iterator().next();
            matchType = MatchType.PHONE_AND_IDENTIFICATION;
        } else if (resolvedIds.size() > 1) {
            return new ResolvedMatch(null, null, Lookup.ambiguous());
        } else {
            return new ResolvedMatch(null, null, Lookup.unmatched(!phoneIds.isEmpty(), !identificationIds.isEmpty()));
        }

        return new ResolvedMatch(customerId, matchType, null);
    }

    private Lookup matchedLookup(
            List<Match> matches,
            Customer customer,
            MatchType matchType) {
        Long customerId = customer.getId();
        String primaryPhone = matches.stream()
                .filter(match -> customerId.equals(match.customerId()))
                .map(Match::primaryPhone)
                .filter(phone -> phone != null && !phone.isBlank())
                .findFirst()
                .orElse(null);
        return new Lookup(customer, matchType, true, true, primaryPhone);
    }

    private Map<Long, Customer> findCustomers(List<IndexedMatch> matches) {
        Set<Long> customerIds = matches.stream()
                .map(IndexedMatch::customerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, Customer> customers = new HashMap<>();
        customerRepository.findAllById(customerIds)
                .forEach(customer -> customers.put(customer.getId(), customer));
        return customers;
    }

    private static List<Match> toMatches(List<IndexedMatch> matches) {
        return matches.stream()
                .map(match -> new Match(match.type(), match.customerId(), match.primaryPhone()))
                .toList();
    }

    private static List<Key> keys(
            List<String> accountNumbers,
            List<String> phoneNumbers,
            List<String> identificationNumbers) {
        return java.util.stream.Stream.of(
                        typedKeys(ACCOUNT, accountNumbers),
                        typedKeys(PHONE, phoneNumbers),
                        typedKeys(IDENTIFICATION, identificationNumbers))
                .flatMap(List::stream)
                .distinct()
                .sorted()
                .toList();
    }

    private static List<Key> typedKeys(String type, List<String> values) {
        return values.stream().map(value -> new Key(type, value)).toList();
    }

    private static List<IndexedKey> indexedKeys(List<LookupCriteria> criteria) {
        List<IndexedKey> keys = new ArrayList<>();
        for (int index = 0; index < criteria.size(); index++) {
            LookupCriteria item = criteria.get(index);
            keys.addAll(indexedTypedKeys(index, ACCOUNT, item.accountNumbers()));
            keys.addAll(indexedTypedKeys(index, PHONE, item.phoneNumbers()));
            keys.addAll(indexedTypedKeys(index, IDENTIFICATION, item.identificationNumbers()));
        }
        return keys.stream().distinct().sorted().toList();
    }

    private static List<IndexedKey> indexedTypedKeys(
            int index,
            String type,
            List<String> values) {
        return values.stream()
                .map(value -> new IndexedKey(index, type, value))
                .toList();
    }

    private static Set<Long> customerIds(List<Match> matches, String type) {
        return matches.stream()
                .filter(match -> type.equals(match.type()))
                .map(Match::customerId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private record Match(String type, Long customerId, String primaryPhone) {
    }

    private record IndexedMatch(int index, String type, Long customerId, String primaryPhone) {
    }

    private record ResolvedMatch(Long customerId, MatchType matchType, Lookup lookup) {
    }

    private record Key(String type, String value) implements Comparable<Key> {
        @Override
        public int compareTo(Key other) {
            int typeComparison = type.compareTo(other.type);
            return typeComparison != 0
                    ? typeComparison
                    : value.compareTo(other.value);
        }
    }

    private record IndexedKey(int index, String type, String value) implements Comparable<IndexedKey> {
        @Override
        public int compareTo(IndexedKey other) {
            int indexComparison = Integer.compare(index, other.index);
            if (indexComparison != 0) {
                return indexComparison;
            }
            int typeComparison = type.compareTo(other.type);
            return typeComparison != 0
                    ? typeComparison
                    : value.compareTo(other.value);
        }
    }

    public record LookupCriteria(
            List<String> accountNumbers,
            List<String> phoneNumbers,
            List<String> identificationNumbers) {
        public LookupCriteria {
            accountNumbers = List.copyOf(accountNumbers == null ? List.of() : accountNumbers);
            phoneNumbers = List.copyOf(phoneNumbers == null ? List.of() : phoneNumbers);
            identificationNumbers = List.copyOf(identificationNumbers == null ? List.of() : identificationNumbers);
        }
    }

    public record Lookup(
            Customer customer,
            MatchType matchType,
            boolean phoneExists,
            boolean identificationExists,
            String primaryPhone) {

        public static Lookup unmatched(
                boolean phoneExists,
                boolean identificationExists) {
            return new Lookup(
                    null,
                    MatchType.NONE,
                    phoneExists,
                    identificationExists,
                    null);
        }

        public static Lookup ambiguous() {
            return new Lookup(null, MatchType.AMBIGUOUS, true, true, null);
        }

        public static Lookup matched(
                Customer customer,
                MatchType matchType,
                String primaryPhone) {
            return new Lookup(customer, matchType, true, true, primaryPhone);
        }

        public boolean hasCustomer() {
            return customer != null;
        }

        public boolean shouldAttachAccount() {
            return MatchType.PHONE_AND_IDENTIFICATION.equals(matchType);
        }

        public boolean isAmbiguous() {
            return MatchType.AMBIGUOUS.equals(matchType);
        }
    }

    public enum MatchType {
        ACCOUNT,
        PHONE_AND_IDENTIFICATION,
        AMBIGUOUS,
        NONE
    }
}
