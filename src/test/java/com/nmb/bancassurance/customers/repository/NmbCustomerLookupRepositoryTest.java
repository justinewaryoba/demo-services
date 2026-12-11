package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository.MatchType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class NmbCustomerLookupRepositoryTest {
    private NmbCustomerLookupRepository repository;

    @BeforeEach
    void setUp() {
        repository = new NmbCustomerLookupRepository(
                mock(JdbcTemplate.class),
                mock(CustomerRepository.class));
    }

    @Test
    void resolveCustomerId_usesLowestCustomerId_forUnresolvedDuplicateAccountOwners() throws Exception {
        Object resolved = invokeResolveCustomerId(
                Set.of(42L, 7L),
                Set.of(),
                Set.of());

        assertEquals(7L, invokeAccessor(resolved, "customerId"));
        assertEquals(MatchType.ACCOUNT, invokeAccessor(resolved, "matchType"));
    }

    @Test
    void resolveCustomerId_preservesMatchingPhoneAndIdentificationOwner() throws Exception {
        Object resolved = invokeResolveCustomerId(
                Set.of(42L, 7L),
                Set.of(42L),
                Set.of(42L));

        assertEquals(42L, invokeAccessor(resolved, "customerId"));
        assertEquals(MatchType.ACCOUNT, invokeAccessor(resolved, "matchType"));
    }

    private Object invokeResolveCustomerId(
            Set<Long> accountIds,
            Set<Long> phoneIds,
            Set<Long> identificationIds) throws Exception {
        Method method = NmbCustomerLookupRepository.class.getDeclaredMethod(
                "resolveCustomerId",
                Set.class,
                Set.class,
                Set.class);
        method.setAccessible(true);
        return method.invoke(repository, accountIds, phoneIds, identificationIds);
    }

    private Object invokeAccessor(Object target, String accessor) throws Exception {
        Method method = target.getClass().getDeclaredMethod(accessor);
        method.setAccessible(true);
        return method.invoke(target);
    }
}
