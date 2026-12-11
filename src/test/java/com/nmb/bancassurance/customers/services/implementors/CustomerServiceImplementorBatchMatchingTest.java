package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.CustomerBaseComponent;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository;
import com.nmb.bancassurance.customers.services.implementors.CustomerServiceImplementor.NmbReconciliationResult;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class CustomerServiceImplementorBatchMatchingTest {
    private CustomerServiceImplementor customerService;

    @BeforeEach
    void setUp() {
        CustomerBaseComponent component = new CustomerBaseComponent(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BaseServiceComponent(null),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        customerService = new CustomerServiceImplementor(
                component,
                mock(NmbCustomerLookupRepository.class));
    }

    @Test
    void matchingBatchResults_deduplicatesByCustomerId_withoutHashingCustomerGraph() {
        Customer customer = Customer.builder().id(42L).build();
        Account account = Account.builder().customer(customer).build();
        customer.setAccounts(List.of(account));

        NmbReconciliationResult firstResult = batchResult(customer, "255700000001");
        NmbReconciliationResult secondResult = batchResult(customer, "255700000002");
        Map<String, NmbReconciliationResult> resultsByKey = Map.of(
                "255700000001", firstResult,
                "255700000002", secondResult);

        Map<Long, NmbReconciliationResult> matches = assertDoesNotThrow(
                () -> customerService.matchingBatchResults(
                        List.of("255700000001", "255700000002"),
                        resultsByKey));

        assertEquals(1, matches.size());
        assertSame(firstResult, matches.get(42L));
    }

    private NmbReconciliationResult batchResult(Customer customer, String primaryPhone) {
        return new NmbReconciliationResult(customer, false, primaryPhone, null, "matched");
    }
}
