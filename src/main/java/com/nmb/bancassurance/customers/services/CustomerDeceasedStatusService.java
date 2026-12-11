package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.DeceasedStatusRevisionDto;
import com.nmb.bancassurance.customers.dtos.CustomerDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.AutomaticDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventPayload;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface CustomerDeceasedStatusService {
    APIResponder<CustomerDeceasedStatusRequestDto> submitMarkRequest(Long customerId, CreateDeceasedStatusRequestDto request);

    APIResponder<CustomerDeceasedStatusRequestDto> submitReversalRequest(Long customerId, CreateDeceasedStatusRequestDto request);

    APIResponder<CustomerDeceasedStatusRequestDto> markDeceasedAutomatically(Long customerId, AutomaticDeceasedStatusRequestDto request);

    void markDeceasedFromEvent(PolicyClaimEventPayload payload);

    APIResponder<CustomerDeceasedStatusRequestDto> decideRequest(Long requestId, DeceasedStatusDecisionDto decision);

    APIResponder<CustomerDeceasedStatusRequestDto> requestRevision(Long requestId, DeceasedStatusRevisionRequestDto revision);

    APIResponder<CustomerDeceasedStatusRequestDto> resubmitAttachment(Long requestId, ResubmitAttachmentDto request);

    APIResponder<CustomerDeceasedStatusRequestDto> fetchRequest(Long requestId);

    APIResponder<List<DeceasedStatusRevisionDto>> fetchRequestTrail(Long requestId);

    APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingMarkRequests(HttpServletRequest request);

    APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingReversalRequests(HttpServletRequest request);

    APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchDeceasedCustomers(HttpServletRequest request);
}
