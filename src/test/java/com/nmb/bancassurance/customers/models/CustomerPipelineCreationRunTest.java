package com.nmb.bancassurance.customers.models;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerPipelineCreationRunTest {
    private static final UUID CREATION_RUN_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_RUN_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

    @Test
    void wasCreatedByPipelineRun_matchesOnlyTheStoredRun() {
        Customer customer = Customer.builder()
                .pipelineCreationRunId(CREATION_RUN_ID)
                .build();

        assertTrue(customer.wasCreatedByPipelineRun(CREATION_RUN_ID));
        assertFalse(customer.wasCreatedByPipelineRun(OTHER_RUN_ID));
        assertFalse(customer.wasCreatedByPipelineRun(null));
    }
}
