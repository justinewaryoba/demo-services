package com.nmb.bancassurance.customers.events.consumers;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventPayload;
import com.nmb.bancassurance.customers.services.CustomerDeceasedStatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PolicyClaimDeceasedConsumerTest {

    private static final Long CUSTOMER_ID = 42L;
    private static final Long DEATH_PROOF_FILE_ID = 900L;
    private static final String CLAIM_NUMBER = "CLM-0001";

    // The same configuration BeansConfig registers, so the wire binds exactly as it does in production.
    @Spy
    private ObjectMapper objectMapper =
     new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Mock
    private CustomerDeceasedStatusService deceasedStatusService;

    @InjectMocks
    private PolicyClaimDeceasedConsumer consumer;

    // The exact envelope claims-service publishes on policy-claim-event.
    private static final String CLAIM_EVENT = """
            {"eventSource":"BANCASSURANCE_CLAIMS_SERVICE","correlationId":"3f1c","eventType":"POLICY_CLAIM_EVENT",
             "payload":{"policyId":11,"eventType":"POLICY_HOLDER_NATURAL_DEATH","claimId":7,"customerId":42,
             "claimNumber":"CLM-0001","policyHolderDeathProofFileId":900}}""";

    private void consume(String message) throws Exception {
        Method listener = PolicyClaimDeceasedConsumer.class
                .getDeclaredMethod("onReceivePolicyClaimEvent", String.class);
        listener.setAccessible(true);
        listener.invoke(consumer, message);
    }

    @Test
    void theSettledClaimIsHandedToTheDeceasedStatusService() throws Exception {
        consume(CLAIM_EVENT);

        ArgumentCaptor<PolicyClaimEventPayload> payload = ArgumentCaptor.forClass(PolicyClaimEventPayload.class);
        verify(deceasedStatusService).markDeceasedFromEvent(payload.capture());

        assertEquals(CUSTOMER_ID, payload.getValue().customerId());
        assertEquals(CLAIM_NUMBER, payload.getValue().claimNumber());
        assertEquals(DEATH_PROOF_FILE_ID, payload.getValue().policyHolderDeathProofFileId());
    }

    @Test
    void anUnreadableMessageIsSwallowedSoTheListenerKeepsConsuming() throws Exception {
        consume("not json");

        verify(deceasedStatusService, never()).markDeceasedFromEvent(any());
    }
}
