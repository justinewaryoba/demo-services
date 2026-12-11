package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerServiceImplementorTransactionTest {
    private static final String CUSTOMER_LIST_TIMEOUT_PROPERTY =
            "${app.config.customer-list.transaction-timeout-seconds}";

    @Test
    void fetchCustomers_usesReadOnlyTransactionWithConfiguredTimeout() throws NoSuchMethodException {
        Method method = CustomerServiceImplementor.class.getMethod("fetchCustomers", HttpServletRequest.class);

        Transactional transactional = method.getAnnotation(Transactional.class);

        assertNotNull(transactional);
        assertTrue(transactional.readOnly());
        assertEquals(CUSTOMER_LIST_TIMEOUT_PROPERTY, transactional.timeoutString());
    }

    @Test
    void incompleteCustomerRepositories_returnSlicesWithoutCountQueries() throws NoSuchMethodException {
        Method unsearched = CustomerRepository.class.getMethod(
                "findIncompleteProfileCustomers",
                List.class,
                boolean.class,
                CustomerStatus.class,
                LocalDateTime.class,
                Pageable.class);
        Method searched = CustomerRepository.class.getMethod(
                "searchIncompleteProfileCustomers",
                String.class,
                List.class,
                boolean.class,
                CustomerStatus.class,
                LocalDateTime.class,
                Pageable.class);

        assertEquals(Slice.class, unsearched.getReturnType());
        assertEquals(Slice.class, searched.getReturnType());
    }

    @Test
    void toProgressivePage_reportsNineElementsAndTwoPagesFromFirstSlice() {
        Pageable pageable = PageRequest.of(0, 8);
        Slice<String> slice = new SliceImpl<>(Collections.nCopies(8, "customer"), pageable, true);

        Page<String> page = CustomerServiceImplementor.toProgressivePage(slice);

        assertEquals(9, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
    }

    @Test
    void toProgressivePage_exposesOnlyTheNextPageWhenMoreCustomersExist() {
        Pageable pageable = PageRequest.of(4, 8);
        Slice<String> slice = new SliceImpl<>(Collections.nCopies(8, "customer"), pageable, true);

        Page<String> page = CustomerServiceImplementor.toProgressivePage(slice);

        assertEquals(41, page.getTotalElements());
        assertEquals(6, page.getTotalPages());
        assertTrue(page.hasNext());
    }

    @Test
    void toProgressivePage_reportsExactTotalOnFinalSlice() {
        Pageable pageable = PageRequest.of(4, 8);
        Slice<String> slice = new SliceImpl<>(Collections.nCopies(3, "customer"), pageable, false);

        Page<String> page = CustomerServiceImplementor.toProgressivePage(slice);

        assertEquals(35, page.getTotalElements());
        assertEquals(5, page.getTotalPages());
        assertTrue(page.isLast());
    }
}
