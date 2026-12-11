package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.CustomerDTO;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerTest {

    @Test
    void toDTO_shouldNotThrow_whenHasCompleteKycIsNull() {
        Customer customer = Customer.builder()
                .firstName("Jane")
                .lastName("Doe")
                .status(CustomerStatus.PENDING)
                .hasCompleteKyc(null)
                .build();

        CustomerDTO dto = assertDoesNotThrow(customer::toDTO);

        assertTrue(dto.isHasIncompleteKyc());
    }

    @Test
    void toDTO_shouldMarkKycAsComplete_onlyWhenFlagIsTrueAndCustomerIsActive() {
        Customer customer = Customer.builder()
                .firstName("Jane")
                .lastName("Doe")
                .status(CustomerStatus.ACTIVE)
                .hasCompleteKyc(Boolean.TRUE)
                .build();

        CustomerDTO dto = customer.toDTO();

        assertTrue(customer.hasCompleteKyc());
        assertFalse(dto.isHasIncompleteKyc());
    }
}
