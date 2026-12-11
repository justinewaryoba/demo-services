package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.CustomerBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.CreateBlacklistRequestDto;
import com.nmb.bancassurance.customers.services.CustomerBlacklistService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerBlacklistControllerTest {
    private static final String BASE_PATH = "/api/v1/customers/restrictions";

    private CustomerBlacklistService blacklistService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        blacklistService = mock(CustomerBlacklistService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerBlacklistController(blacklistService))
                .build();
    }

    @Test
    void createBlacklistRequest_validatesAndDelegatesTheRestrictionRequest() throws Exception {
        when(blacklistService.createBlacklistRequest(any()))
                .thenReturn(APIResponder.ok("Blacklist request submitted successfully"));

        mockMvc.perform(post(BASE_PATH + "/blacklist-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerType": "INDIVIDUAL",
                                  "customerId": 42,
                                  "reason": "FRAUD",
                                  "narration": "Verified fraud evidence"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<CreateBlacklistRequestDto> request =
                ArgumentCaptor.forClass(CreateBlacklistRequestDto.class);
        verify(blacklistService).createBlacklistRequest(request.capture());
        assertEquals(42L, request.getValue().getCustomerId());
    }

    @Test
    void createBlacklistRequest_rejectsANonPositiveSubjectIdBeforeCallingTheService() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/blacklist-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerType": "INDIVIDUAL",
                                  "customerId": 0,
                                  "reason": "FRAUD",
                                  "narration": "Verified fraud evidence"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(blacklistService, never()).createBlacklistRequest(any());
    }

    @Test
    void decideBlacklistRequest_rejectsANonPositiveRequestIdBeforeCallingTheService() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/requests/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "APPROVED"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(blacklistService, never())
                .decideBlacklistRequest(any(), any(BlacklistDecisionDto.class));
    }

    @Test
    void fetchRequest_serializesFormattedAuditTimestamps() throws Exception {
        CustomerBlacklistRequestDto response = CustomerBlacklistRequestDto.builder()
                .createdAt("2026-01-02T06:04:05.678+03:00")
                .updatedAt("2026-01-03T07:05:06.789+03:00")
                .resubmittedBy("maker.one")
                .resubmittedAt("2026-01-03T07:05:06.789+03:00")
                .build();
        when(blacklistService.fetchRequest(1L))
                .thenReturn(APIResponder.ok("Blacklist request fetched successfully", response));

        mockMvc.perform(get(BASE_PATH + "/requests/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdAt").value("2026-01-02T06:04:05.678+03:00"))
                .andExpect(jsonPath("$.data.updatedAt").value("2026-01-03T07:05:06.789+03:00"))
                .andExpect(jsonPath("$.data.resubmittedBy").value("maker.one"))
                .andExpect(jsonPath("$.data.resubmittedAt").value("2026-01-03T07:05:06.789+03:00"));
    }
}
