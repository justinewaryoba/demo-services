package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.BlacklistRevisionDto;
import com.nmb.bancassurance.customers.dtos.CustomerBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.services.CustomerBlacklistService;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.annotations.RequirePermission;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/customers/restrictions")
public class CustomerBlacklistController {
    private final CustomerBlacklistService customerBlacklistService;

    @PostMapping("blacklist-requests")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<CustomerBlacklistRequestDto> createBlacklistRequest(@Valid @RequestBody CreateBlacklistRequestDto request) {
        return customerBlacklistService.createBlacklistRequest(request);
    }

    @PostMapping("whitelist-requests")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<CustomerBlacklistRequestDto> createWhitelistRequest(@Valid @RequestBody CreateBlacklistRequestDto request) {
        return customerBlacklistService.createWhitelistRequest(request);
    }

    @PatchMapping("requests/{requestId}")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder<CustomerBlacklistRequestDto> decideBlacklistRequest(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody BlacklistDecisionDto decision) {
        return customerBlacklistService.decideBlacklistRequest(requestId, decision);
    }

    @PatchMapping("requests/{requestId}/revision")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder<CustomerBlacklistRequestDto> requestRevision(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody BlacklistRevisionRequestDto revision) {
        return customerBlacklistService.requestRevision(requestId, revision);
    }

    @PatchMapping("requests/{requestId}/attachment")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER})
    public APIResponder<CustomerBlacklistRequestDto> reUploadAttachment(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody ResubmitAttachmentDto request) {
        return customerBlacklistService.resubmitAttachment(requestId, request);
    }

    @GetMapping("requests/{requestId}")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder<CustomerBlacklistRequestDto> fetchRequest(@Valid @Positive @NotNull @PathVariable Long requestId) {
        return customerBlacklistService.fetchRequest(requestId);
    }

    @GetMapping("requests/{requestId}/trails")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder<List<BlacklistRevisionDto>> fetchRequestTrail(@Valid @Positive @NotNull @PathVariable Long requestId) {
        return customerBlacklistService.fetchRequestTrail(requestId);
    }

    @GetMapping("blacklist-requests")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistRequests(HttpServletRequest request) {
        return customerBlacklistService.fetchBlacklistRequests(request);
    }

    @GetMapping("whitelist-requests")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchWhitelistRequests(HttpServletRequest request) {
        return customerBlacklistService.fetchWhitelistRequests(request);
    }

    @GetMapping("blacklisted")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistedCustomers(HttpServletRequest request) {
        return customerBlacklistService.fetchBlacklistedCustomers(request);
    }

    @GetMapping("pending-blacklist")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingBlacklistCustomers(HttpServletRequest request) {
        return customerBlacklistService.fetchPendingBlacklistCustomers(request);
    }

    @GetMapping("pending-whitelist")
    @RequirePermission({PermissionValues.VIEW_CUSTOMERS_LIST, PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER})
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingWhitelistCustomers(HttpServletRequest request) {
        return customerBlacklistService.fetchPendingWhitelistCustomers(request);
    }
}
