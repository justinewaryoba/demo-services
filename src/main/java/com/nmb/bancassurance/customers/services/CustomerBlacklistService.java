package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.dtos.BlacklistRevisionDto;
import com.nmb.bancassurance.customers.dtos.CustomerBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public interface CustomerBlacklistService {
    APIResponder<CustomerBlacklistRequestDto> createBlacklistRequest(CreateBlacklistRequestDto request);

    APIResponder<CustomerBlacklistRequestDto> createWhitelistRequest(CreateBlacklistRequestDto request);

    APIResponder<CustomerBlacklistRequestDto> decideBlacklistRequest(Long requestId, BlacklistDecisionDto decision);

    APIResponder<CustomerBlacklistRequestDto> requestRevision(Long requestId, BlacklistRevisionRequestDto revision);

    APIResponder<CustomerBlacklistRequestDto> resubmitAttachment(Long requestId, ResubmitAttachmentDto request);

    APIResponder<CustomerBlacklistRequestDto> fetchRequest(Long requestId);

    APIResponder<List<BlacklistRevisionDto>> fetchRequestTrail(Long requestId);

    APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistRequests(HttpServletRequest request);

    APIResponder.Paginated<CustomerBlacklistRequestDto> fetchWhitelistRequests(HttpServletRequest request);

    APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistedCustomers(HttpServletRequest request);

    APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingBlacklistCustomers(HttpServletRequest request);

    APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingWhitelistCustomers(HttpServletRequest request);
}
