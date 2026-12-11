package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BranchBatchRequestValidationTest {

    private static final ValidatorFactory VALIDATOR_FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = VALIDATOR_FACTORY.getValidator();

    @AfterAll
    static void closeValidatorFactory() {
        VALIDATOR_FACTORY.close();
    }

    @Test
    void validatesLengthsAfterTrimmingValues() {
        var item = new BranchBatchItemRequest(" 1 ", " a ");

        var violations = VALIDATOR.validate(new BranchBatchRequest(List.of(item)));

        assertEquals(2, violations.size());
    }

    @Test
    void rejectsNullBatchItems() {
        var violations = VALIDATOR.validate(
                new BranchBatchRequest(Collections.singletonList(null)));

        assertEquals(1, violations.size());
        assertEquals("Branch item is required", violations.iterator().next().getMessage());
    }
}
