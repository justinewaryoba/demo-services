package com.nmb.bancassurance.customers.controllers;

import com.nmb.bancassurance.customers.dtos.DeceasedStatusRevisionDto;
import com.nmb.bancassurance.customers.dtos.CustomerDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.AutomaticDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.services.CustomerDeceasedStatusService;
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
@RequestMapping("/api/v1/customers/deceased")
public class CustomerDeceasedStatusController {
    private final CustomerDeceasedStatusService deceasedStatusService;

    @PostMapping("{customerId}/mark-requests")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_MAKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> submitMarkRequest(
     @Valid @Positive @NotNull @PathVariable Long customerId, @Valid @RequestBody CreateDeceasedStatusRequestDto request) {
        return deceasedStatusService.submitMarkRequest(customerId, request);
    }

    @PostMapping("{customerId}/reversal-requests")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_MAKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> submitReversalRequest(@Valid @Positive @NotNull @PathVariable Long customerId, @Valid @RequestBody CreateDeceasedStatusRequestDto request) {
        return deceasedStatusService.submitReversalRequest(customerId, request);
    }

    @PostMapping("{customerId}/automatic-marks")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_MAKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> markDeceasedAutomatically(@Valid @Positive @NotNull @PathVariable Long customerId, @Valid @RequestBody AutomaticDeceasedStatusRequestDto request) {
        return deceasedStatusService.markDeceasedAutomatically(customerId, request);
    }

    @PatchMapping("requests/{requestId}")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_CHECKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> decideRequest(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody DeceasedStatusDecisionDto decision) {
        return deceasedStatusService.decideRequest(requestId, decision);
    }

    @PatchMapping("requests/{requestId}/revision")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_CHECKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> requestRevision(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody DeceasedStatusRevisionRequestDto revision) {
        return deceasedStatusService.requestRevision(requestId, revision);
    }

    @PatchMapping("requests/{requestId}/attachment")
    @RequirePermission(PermissionValues.UPDATE_CUSTOMER_MAKER)
    public APIResponder<CustomerDeceasedStatusRequestDto> resubmitAttachment(@Valid @Positive @NotNull @PathVariable Long requestId, @Valid @RequestBody ResubmitAttachmentDto request) {
        return deceasedStatusService.resubmitAttachment(requestId, request);
    }

    @GetMapping("requests/{requestId}")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER, PermissionValues.VIEW_CUSTOMERS_LIST})
    public APIResponder<CustomerDeceasedStatusRequestDto> fetchRequest(@Valid @Positive @NotNull @PathVariable Long requestId) {
        return deceasedStatusService.fetchRequest(requestId);
    }

    @GetMapping("requests/{requestId}/trails")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER, PermissionValues.VIEW_CUSTOMERS_LIST})
    public APIResponder<List<DeceasedStatusRevisionDto>> fetchRequestTrail(@Valid @Positive @NotNull @PathVariable Long requestId) {
        return deceasedStatusService.fetchRequestTrail(requestId);
    }

    @GetMapping("requests/pending-deceased")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER, PermissionValues.VIEW_CUSTOMERS_LIST})
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingMarkRequests(HttpServletRequest request) {
        return deceasedStatusService.fetchPendingMarkRequests(request);
    }

    @GetMapping("requests/pending-reversals")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER, PermissionValues.VIEW_CUSTOMERS_LIST})
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingReversalRequests(HttpServletRequest request) {
        return deceasedStatusService.fetchPendingReversalRequests(request);
    }

    @GetMapping("deceased-customers")
    @RequirePermission({PermissionValues.UPDATE_CUSTOMER_MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER, PermissionValues.VIEW_CUSTOMERS_LIST})
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchDeceasedCustomers(HttpServletRequest request) {
        return deceasedStatusService.fetchDeceasedCustomers(request);
    }
}
