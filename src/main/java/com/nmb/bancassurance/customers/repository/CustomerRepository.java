package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.projections.SegmentTrendStatsProjection;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@SuppressWarnings({"unused"})
public interface CustomerRepository extends BaseRepository<Customer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT customer FROM Customer customer WHERE customer.id = :customerId AND customer.deletedAt IS NULL")
    Optional<Customer> findByIdForRestrictionUpdate(@Param("customerId") Long customerId);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND COALESCE(c.isForeigner, false) = false
        AND c.status IN :statuses
        AND c.createdAt >= :addedPeriodStart
     """)
    Page<Customer> findAll(@Param("searchQuery") String q, List<ClientType> types, List<CustomerStatus> statuses,
                           @Param("addedPeriodStart") LocalDateTime addedPeriodStart, Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND COALESCE(c.isForeigner, false) = false
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = true
     """)
    Page<Customer> findAllDeceased(@Param("searchQuery") String q,
                                   @Param("types") List<ClientType> types,
                                   @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                   Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND COALESCE(c.isForeigner, false) = false
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = false
        AND c.id IN (
            SELECT r.customerId FROM CustomerBlacklistRequest r
            WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
              AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                           WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
              AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
        )
     """)
    Page<Customer> findAllByBlacklistState(@Param("searchQuery") String q,
                                           @Param("types") List<ClientType> types,
                                           @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                           @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                           @Param("blacklistStates") List<String> blacklistStates,
                                           Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND COALESCE(c.isForeigner, false) = false
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = false
        AND c.id NOT IN (
            SELECT r.customerId FROM CustomerBlacklistRequest r
            WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
              AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                           WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
              AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
        )
        AND c.id IN (
            SELECT d.customer.id FROM CustomerDeceasedStatusRequest d
            WHERE d.action = MARK_DECEASED AND d.status IN :openDeceasedStatuses AND d.deletedAt IS NULL
        )
     """)
    Page<Customer> findAllPendingDeceased(@Param("searchQuery") String q,
                                          @Param("types") List<ClientType> types,
                                          @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                          @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                          @Param("blacklistStates") List<String> blacklistStates,
                                          @Param("openDeceasedStatuses") Collection<DeceasedStatusRequestStatus> openDeceasedStatuses,
                                          Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND COALESCE(c.isForeigner, false) = false
        AND c.status IN :statuses
        AND COALESCE(c.hasCompleteKyc, false) = :hasCompleteKyc
        AND c.createdAt >= :addedPeriodStart
     """)
    Page<Customer> findByProfileKycState(@Param("searchQuery") String q,
                                         @Param("types") List<ClientType> types,
                                         @Param("statuses") List<CustomerStatus> statuses,
                                         @Param("hasCompleteKyc") boolean hasCompleteKyc,
                                         @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                         Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, ''), ' ',
                 COALESCE(c.organizationName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM Account a
                 WHERE a.customer = c
                   AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
        )
        AND c.clientType IN :types
        AND c.isForeigner = false
        AND (c.hasCompleteKyc = :hasCompleteKyc OR c.status = :status)
        AND c.createdAt >= :addedPeriodStart
     """)
    Slice<Customer> searchIncompleteProfileCustomers(@Param("searchQuery") String q,
                                                      @Param("types") List<ClientType> types,
                                                      @Param("hasCompleteKyc") boolean hasCompleteKyc,
                                                      @Param("status") CustomerStatus status,
                                                      @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                      Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE c.clientType IN :types
           AND c.isForeigner = false
           AND (c.hasCompleteKyc = :hasCompleteKyc OR c.status = :status)
           AND c.createdAt >= :addedPeriodStart
     """)
    Slice<Customer> findIncompleteProfileCustomers(@Param("types") List<ClientType> types,
                                                    @Param("hasCompleteKyc") boolean hasCompleteKyc,
                                                    @Param("status") CustomerStatus status,
                                                    @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                    Pageable pageable);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN FETCH c.phoneNumbers p
         WHERE c.id = :customerId
     """)
    Optional<Customer> findCustomerWithPhoneNumbers(Long customerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN FETCH c.emailAddresses e
         WHERE c.id = :customerId
     """)
    Optional<Customer> findCustomerWithEmailAddresses(Long customerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN FETCH c.addresses a
         WHERE c.id = :customerId
     """)
    Optional<Customer> findCustomerWithAddresses(Long customerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN FETCH c.accounts a
         WHERE c.id = :customerId
     """)
    Optional<Customer> findCustomerWithAccounts(Long customerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN c.phoneNumbers p
         LEFT JOIN c.accounts a
         LEFT JOIN c.identifications i
         WHERE p.number = :phone
         OR a.accountNumber = :accountNumber
         OR i.idNumber = :nationalId
     """)
    Optional<Customer> findCustomerByAccountOrPhoneOrNationalId(@Param("phone") String phone, @Param("accountNumber") String accountNumber, @Param("nationalId") String nationalId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN c.phoneNumbers p
         LEFT JOIN c.accounts a
         LEFT JOIN c.identifications i
         WHERE p.number IN :phoneNumbers
         OR a.accountNumber IN :accountNumbers
         OR i.idNumber IN :idTypes
         ORDER BY c.userNumber DESC
         LIMIT 1
     """)
    Optional<Customer> findByPhonesAndAccount(@Param("phoneNumbers") List<String> phoneNumbers, @Param("accountNumbers") List<String> accountNumbers, @Param("idTypes") List<String> idTypes);

    @Query("SELECT COUNT(*) FROM Customer c WHERE c.deletedAt IS NULL AND c.status <> :excludedStatus")
    Long countAllAvailableCustomers(@Param("excludedStatus") CustomerStatus excludedStatus);

    @Query("""
         SELECT COUNT(DISTINCT c)
         FROM Customer c
         JOIN c.accounts a
         WHERE c.deletedAt IS NULL
           AND c.status = :activeStatus
           AND COALESCE(c.hasCompleteKyc, false) = true
     """)
    Long countAllNmbCustomersWithAccount(@Param("activeStatus") CustomerStatus activeStatus);

    @Query("SELECT COUNT(*) FROM Customer c WHERE c.isNmbCustomer IS TRUE AND c.deletedAt IS NULL AND c.status <> :excludedStatus")
    Long countAllNmbCustomers(@Param("excludedStatus") CustomerStatus excludedStatus);

    @Query("""
         SELECT DISTINCT c FROM Customer c
         LEFT JOIN FETCH c.employmentInfo ei
         LEFT JOIN FETCH c.addresses i
         WHERE c.id = :customerId
     """)
    Optional<Customer> findCustomerWithAllRelations(@Param("customerId") Long customerId);

    long countAllByStatus(CustomerStatus status);

    @Query("""
         SELECT COUNT(c)
         FROM Customer c
         WHERE c.deletedAt IS NULL
             AND c.clientType = :type
           AND (COALESCE(c.hasCompleteKyc, false) = false OR c.status = :status)
     """)
    long countAllIncompleteCustomers(ClientType type, CustomerStatus status);

    @Query("""
         SELECT COUNT(c) AS totalCustomers,
                COALESCE(SUM(CASE WHEN c.createdAt >= :monthStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisMonth,
                COALESCE(SUM(CASE WHEN c.createdAt >= :quarterStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisQuarter
         FROM Customer c
         WHERE c.deletedAt IS NULL
           AND c.clientType = :type
           AND COALESCE(c.isForeigner, false) = :isForeigner
           AND c.status = :activeStatus
           AND COALESCE(c.hasCompleteKyc, false) = true
     """)
    SegmentTrendStatsProjection completeIndividualTrend(@Param("type") ClientType type,
                                                        @Param("isForeigner") boolean isForeigner,
                                                        @Param("activeStatus") CustomerStatus activeStatus,
                                                        @Param("monthStart") LocalDateTime monthStart,
                                                        @Param("quarterStart") LocalDateTime quarterStart);

    @Query("""
         SELECT COUNT(c) AS totalCustomers,
                COALESCE(SUM(CASE WHEN c.createdAt >= :monthStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisMonth,
                COALESCE(SUM(CASE WHEN c.createdAt >= :quarterStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisQuarter
         FROM Customer c
         WHERE c.deletedAt IS NULL
           AND c.clientType = :type
           AND (COALESCE(c.hasCompleteKyc, false) = false OR c.status = :pendingStatus)
     """)
    SegmentTrendStatsProjection incompleteIndividualTrend(@Param("type") ClientType type,
                                                          @Param("pendingStatus") CustomerStatus pendingStatus,
                                                          @Param("monthStart") LocalDateTime monthStart,
                                                          @Param("quarterStart") LocalDateTime quarterStart);

    @Query("""
         SELECT COUNT(c)
         FROM Customer c
         WHERE c.deletedAt IS NULL
           AND c.clientType = :type
           AND (c.isNmbCustomer IS FALSE OR c.isNmbCustomer IS NULL)
     """)
    long countAllNonNmbCustomers(ClientType type);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN c.phoneNumbers p
         WHERE p.number IN :phoneNumbers
         AND c.id != :excludeCustomerId
     """)
    Optional<Customer> findByPhoneNumbersExcludingCustomer(@Param("phoneNumbers") List<String> phoneNumbers, @Param("excludeCustomerId") Long excludeCustomerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN c.identifications i
         WHERE i.idNumber IN :idNumbers
         AND c.id != :excludeCustomerId
     """)
    Optional<Customer> findByIdNumbersExcludingCustomer(@Param("idNumbers") List<String> idNumbers, @Param("excludeCustomerId") Long excludeCustomerId);

    @Query("""
         SELECT c FROM Customer c
         LEFT JOIN c.accounts a
         WHERE a.accountNumber IN :accountNumbers
         AND c.id != :excludeCustomerId
     """)
    Optional<Customer> findByAccountNumbersExcludingCustomer(@Param("accountNumbers") List<String> accountNumbers, @Param("excludeCustomerId") Long excludeCustomerId);

    @Query("""
         SELECT c FROM Customer c
         WHERE c.id = :organizationId
           AND c.clientType = :clientType
     """)
    Optional<Customer> findOrganizationById(@Param("organizationId") Long organizationId, @Param("clientType") ClientType clientType);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM Identification i
                 WHERE i.customer = c
                   AND LOWER(COALESCE(i.idNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
         )
        AND c.isForeigner = TRUE
        AND c.clientType = INDIVIDUAL
        AND EXISTS (
             SELECT 1
             FROM ForeignerCustomerMapping f
             WHERE f.customer = c
               AND f.foreignerStatus IN :statuses
        )
        AND c.createdAt >= :addedPeriodStart
     """)
    Page<Customer> findAllForeigners(@Param("searchQuery") String q, @Param("statuses") List<ForeignerCustomerStatus> statuses,
                                     @Param("addedPeriodStart") LocalDateTime addedPeriodStart, Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM Identification i
                 WHERE i.customer = c
                   AND LOWER(COALESCE(i.idNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
         )
        AND c.isForeigner = TRUE
        AND c.clientType = INDIVIDUAL
        AND EXISTS (
             SELECT 1
             FROM ForeignerCustomerMapping f
             WHERE f.customer = c
               AND f.foreignerStatus IN :statuses
        )
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = true
     """)
    Page<Customer> findAllForeignersDeceased(@Param("searchQuery") String q,
                                             @Param("statuses") List<ForeignerCustomerStatus> statuses,
                                             @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                             Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM Identification i
                 WHERE i.customer = c
                   AND LOWER(COALESCE(i.idNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
         )
        AND c.isForeigner = TRUE
        AND c.clientType = INDIVIDUAL
        AND EXISTS (
             SELECT 1
             FROM ForeignerCustomerMapping f
             WHERE f.customer = c
               AND f.foreignerStatus IN :statuses
        )
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = false
        AND c.id IN (
            SELECT r.customerId FROM CustomerBlacklistRequest r
            WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
              AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                           WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
              AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
        )
     """)
    Page<Customer> findAllForeignersByBlacklistState(@Param("searchQuery") String q,
                                                     @Param("statuses") List<ForeignerCustomerStatus> statuses,
                                                     @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                     @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                                     @Param("blacklistStates") List<String> blacklistStates,
                                                     Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE (
             :searchQuery IS NULL
             OR TRIM(:searchQuery) = ''
             OR LOWER(CONCAT(
                 COALESCE(c.username, ''), ' ',
                 COALESCE(c.userNumber, ''), ' ',
                 COALESCE(c.firstName, ''), ' ',
                 COALESCE(c.middleName, ''), ' ',
                 COALESCE(c.lastName, '')
             )) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING) , '%'))
             OR EXISTS (
                 SELECT 1 FROM PhoneNumber p
                 WHERE p.customer = c
                   AND LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM EmailAddress e
                 WHERE e.customer = c
                   AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
             OR EXISTS (
                 SELECT 1 FROM Identification i
                 WHERE i.customer = c
                   AND LOWER(COALESCE(i.idNumber, '')) LIKE LOWER(CONCAT('%', CAST(:searchQuery AS STRING), '%'))
             )
         )
        AND c.isForeigner = TRUE
        AND c.clientType = INDIVIDUAL
        AND EXISTS (
             SELECT 1
             FROM ForeignerCustomerMapping f
             WHERE f.customer = c
               AND f.foreignerStatus IN :statuses
        )
        AND c.createdAt >= :addedPeriodStart
        AND COALESCE(c.isDeceased, false) = false
        AND c.id NOT IN (
            SELECT r.customerId FROM CustomerBlacklistRequest r
            WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
              AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                           WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
              AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
        )
        AND c.id IN (
            SELECT d.customer.id FROM CustomerDeceasedStatusRequest d
            WHERE d.action = MARK_DECEASED AND d.status IN :openDeceasedStatuses AND d.deletedAt IS NULL
        )
     """)
    Page<Customer> findAllForeignersPendingDeceased(@Param("searchQuery") String q,
                                                    @Param("statuses") List<ForeignerCustomerStatus> statuses,
                                                    @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                    @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                                    @Param("blacklistStates") List<String> blacklistStates,
                                                    @Param("openDeceasedStatuses") Collection<DeceasedStatusRequestStatus> openDeceasedStatuses,
                                                    Pageable pageable);

    @Query("""
         SELECT c
         FROM Customer c
         WHERE c.isForeigner = TRUE
           AND c.clientType = INDIVIDUAL
           AND EXISTS (
             SELECT 1
             FROM ForeignerCustomerMapping f
             WHERE f.customer = c
               AND f.foreignerStatus IN :statuses
           )
           AND c.createdAt >= :addedPeriodStart
     """)
    Page<Customer> findAllForeignersByStatuses(@Param("statuses") List<ForeignerCustomerStatus> statuses,
                                               @Param("addedPeriodStart") LocalDateTime addedPeriodStart, Pageable pageable);

    Optional<Customer> findByIdAndIsForeignerTrueAndClientType(Long id, ClientType clientType);
}
