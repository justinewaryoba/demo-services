package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.CustomerDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.AutomaticDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.customers.services.CustomerDeceasedStatusService;
import com.nmb.bancassurance.customers.services.NationalityService;
import com.nmb.bancassurance.customers.services.RelativeService;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.PaginatedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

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

class CustomerDeceasedStatusControllerTest {
    private static final String BASE_PATH = "/api/v1/customers/deceased";

    private CustomerDeceasedStatusService deceasedStatusService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        deceasedStatusService = mock(CustomerDeceasedStatusService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerDeceasedStatusController(deceasedStatusService))
                .build();
    }

    @Test
    void submitMarkRequest_validatesAndDelegatesTheManualRequest() throws Exception {
        when(deceasedStatusService.submitMarkRequest(any(), any()))
                .thenReturn(APIResponder.ok("Deceased-status marking request submitted successfully"));

        mockMvc.perform(post(BASE_PATH + "/42/mark-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attachmentFileId": 10,
                                  "reason": "Death certificate received",
                                  "accountNumber": "0011223344556"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<CreateDeceasedStatusRequestDto> request =
                ArgumentCaptor.forClass(CreateDeceasedStatusRequestDto.class);
        verify(deceasedStatusService).submitMarkRequest(org.mockito.ArgumentMatchers.eq(42L), request.capture());
        assertEquals(10L, request.getValue().getAttachmentFileId());
    }

    @Test
    void submitMarkRequest_rejectsAMissingEvidenceAttachmentBeforeCallingTheService() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/42/mark-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(deceasedStatusService, never()).submitMarkRequest(any(), any());
    }

    @Test
    void markDeceasedAutomatically_requiresAnIdempotencyReferenceBeforeCallingTheService() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/42/automatic-marks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attachmentFileId": 10,
                                  "reason": "Death certificate received"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(deceasedStatusService, never()).markDeceasedAutomatically(any(), any());
    }

    @Test
    void markDeceasedAutomatically_delegatesTheEvidenceAndReference() throws Exception {
        when(deceasedStatusService.markDeceasedAutomatically(any(), any()))
                .thenReturn(APIResponder.ok("Customer marked deceased automatically"));

        mockMvc.perform(post(BASE_PATH + "/42/automatic-marks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attachmentFileId": 10,
                                  "sourceReference": "CLM-2026-001",
                                  "reason": "Death confirmed during claim intimation"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<AutomaticDeceasedStatusRequestDto> request =
                ArgumentCaptor.forClass(AutomaticDeceasedStatusRequestDto.class);
        verify(deceasedStatusService).markDeceasedAutomatically(org.mockito.ArgumentMatchers.eq(42L), request.capture());
        assertEquals("CLM-2026-001", request.getValue().getSourceReference());
    }

    @Test
    void fetchPendingMarkRequests_delegatesToTheDedicatedServiceMethod() throws Exception {
        when(deceasedStatusService.fetchPendingMarkRequests(any()))
                .thenReturn(emptyPendingResponse("Pending deceased requests fetched successfully"));

        mockMvc.perform(get(BASE_PATH + "/requests/pending-deceased"))
                .andExpect(status().isOk());

        verify(deceasedStatusService).fetchPendingMarkRequests(any());
    }

    @Test
    void fetchPendingReversalRequests_delegatesToTheDedicatedServiceMethod() throws Exception {
        when(deceasedStatusService.fetchPendingReversalRequests(any()))
                .thenReturn(emptyPendingResponse("Pending deceased reversal requests fetched successfully"));

        mockMvc.perform(get(BASE_PATH + "/requests/pending-reversals"))
                .andExpect(status().isOk());

        verify(deceasedStatusService).fetchPendingReversalRequests(any());
    }

    @Test
    void fetchDeceasedCustomers_delegatesToTheDedicatedServiceMethod() throws Exception {
        when(deceasedStatusService.fetchDeceasedCustomers(any()))
                .thenReturn(emptyPendingResponse("Deceased customers fetched successfully"));

        mockMvc.perform(get(BASE_PATH + "/deceased-customers"))
                .andExpect(status().isOk());

        verify(deceasedStatusService).fetchDeceasedCustomers(any());
    }

    @Test
    void fetchRequestTrail_delegatesToTheDedicatedServiceMethod() throws Exception {
        when(deceasedStatusService.fetchRequestTrail(any()))
                .thenReturn(APIResponder.ok("Deceased-status request trail fetched successfully", List.of()));

        mockMvc.perform(get(BASE_PATH + "/requests/7/trails"))
                .andExpect(status().isOk());

        verify(deceasedStatusService).fetchRequestTrail(7L);
    }

    @Test
    void fetchPendingMarkRequests_doesNotFallThroughToCustomerByIdRouting() throws Exception {
        CustomerService customerService = mock(CustomerService.class);
        RelativeService relativeService = mock(RelativeService.class);
        NationalityService nationalityService = mock(NationalityService.class);

        MockMvc routingMvc = MockMvcBuilders
                .standaloneSetup(
                        new CustomerController(customerService, relativeService, nationalityService),
                        new CustomerDeceasedStatusController(deceasedStatusService))
                .build();

        when(deceasedStatusService.fetchPendingMarkRequests(any()))
                .thenReturn(emptyPendingResponse("Pending deceased requests fetched successfully"));

        routingMvc.perform(get(BASE_PATH + "/requests/pending-deceased"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Pending deceased requests fetched successfully"));

        verify(deceasedStatusService).fetchPendingMarkRequests(any());
        verify(customerService, never()).fetchCustomerById(any());
    }

    @Test
    void requestRevision_validatesAndDelegatesTheRevisionRequest() throws Exception {
        when(deceasedStatusService.requestRevision(any(), any()))
                .thenReturn(APIResponder.ok("Deceased-status marking request sent back for revision"));

        mockMvc.perform(patch(BASE_PATH + "/requests/7/revision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "remarks": "Attachment is illegible, please re-upload"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<DeceasedStatusRevisionRequestDto> revision =
                ArgumentCaptor.forClass(DeceasedStatusRevisionRequestDto.class);
        verify(deceasedStatusService).requestRevision(org.mockito.ArgumentMatchers.eq(7L), revision.capture());
        assertEquals("Attachment is illegible, please re-upload", revision.getValue().getRemarks());
    }

    @Test
    void requestRevision_rejectsBlankRemarksBeforeCallingTheService() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/requests/7/revision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(deceasedStatusService, never()).requestRevision(any(), any());
    }

    @Test
    void resubmitAttachment_validatesAndDelegatesTheReUpload() throws Exception {
        when(deceasedStatusService.resubmitAttachment(any(), any()))
                .thenReturn(APIResponder.ok("Deceased-status marking attachment re-uploaded for review"));

        mockMvc.perform(patch(BASE_PATH + "/requests/7/attachment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "attachmentFileId": 11
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<ResubmitAttachmentDto> request =
                ArgumentCaptor.forClass(ResubmitAttachmentDto.class);
        verify(deceasedStatusService).resubmitAttachment(org.mockito.ArgumentMatchers.eq(7L), request.capture());
        assertEquals(11L, request.getValue().getAttachmentFileId());
    }

    @Test
    void resubmitAttachment_rejectsAMissingAttachmentBeforeCallingTheService() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/requests/7/attachment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(deceasedStatusService, never()).resubmitAttachment(any(), any());
    }

    private APIResponder.Paginated<CustomerDeceasedStatusRequestDto> emptyPendingResponse(String message) {
        return APIResponder.ok(message,
                new PaginatedData<>(
                        new PaginatedData.Pagination(0, 1, 0, 10),
                        List.of()
                ));
    }
}
