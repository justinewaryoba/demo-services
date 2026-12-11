package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.BlacklistBaseComponent;
import com.nmb.bancassurance.customers.components.BlacklistCustomerDetailsResolver;
import com.nmb.bancassurance.customers.components.BlacklistCustomerDetailsResolver.BlacklistCustomerDetails;
import com.nmb.bancassurance.customers.components.CustomerRestrictionResolver;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.dtos.BlacklistRevisionDto;
import com.nmb.bancassurance.customers.dtos.CustomerBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.RequestQueryParams;
import com.nmb.bancassurance.customers.dtos.request.BlacklistDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRevision;
import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.CustomerBlacklistService;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.AuditTrailRequest;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class CustomerBlacklistServiceImpl extends BaseServiceImplementor implements CustomerBlacklistService {
    private static final String CHECKER_NOTIFICATION_AUDIENCE = PermissionValues.UPDATE_CUSTOMER_CHECKER;
    private static final String NOTIFICATION_AUDIENCE_CHECKER = "CHECKER";
    private static final String REQUEST_OWNER_PREFIX = "Your ";

    private final CustomerRepository customerRepository;
    private final CustomerBlacklistRequestRepository blacklistRequestRepository;
    private final CustomerBlacklistRevisionRepository blacklistRevisionRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final BlacklistCustomerDetailsResolver customerDetailsResolver;
    private final GroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;
    private final MediaServiceClient mediaServiceClient;
    private final ApplicationEventPublisher eventPublisher;

    public CustomerBlacklistServiceImpl(BlacklistBaseComponent blacklistBaseComponent) {
        super(blacklistBaseComponent.getBaseServiceComponent());
        this.customerRepository = blacklistBaseComponent.getCustomerRepository();
        this.blacklistRequestRepository = blacklistBaseComponent.getBlacklistRequestRepository();
        this.blacklistRevisionRepository = blacklistBaseComponent.getBlacklistRevisionRepository();
        this.restrictionResolver = blacklistBaseComponent.getRestrictionResolver();
        this.customerDetailsResolver = blacklistBaseComponent.getCustomerDetailsResolver();
        this.groupRepository = blacklistBaseComponent.getGroupRepository();
        this.organizationRepository = blacklistBaseComponent.getOrganizationRepository();
        this.mediaServiceClient = blacklistBaseComponent.getMediaServiceClient();
        this.eventPublisher = blacklistBaseComponent.getEventPublisher();
    }

    @Override
    public APIResponder<CustomerBlacklistRequestDto> decideBlacklistRequest(Long requestId, BlacklistDecisionDto decision) {
        return handledAPIResponse(() -> decisionValidationError(decision).orElseGet(() -> decideExistingRequest(requestId, decision)));
    }

    private Optional<APIResponder<CustomerBlacklistRequestDto>> decisionValidationError(BlacklistDecisionDto decision) {
        if (decision.isNotADecision()) {
            return Optional.of(APIResponder.error(HttpStatus.BAD_REQUEST, "A decision must be either APPROVED or REJECTED."));
        }
        if (decision.isMissingRejectionRemarks()) {
            return Optional.of(APIResponder.error(HttpStatus.BAD_REQUEST, "Remarks are required when rejecting a request."));
        }
        return Optional.empty();
    }

    private APIResponder<CustomerBlacklistRequestDto> decideExistingRequest(Long requestId, BlacklistDecisionDto decision) {
        return blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> decidePendingRequest(requestId, request, decision))
         .orElseGet(() -> requestNotFound(requestId));
    }

    private APIResponder<CustomerBlacklistRequestDto> decidePendingRequest(Long requestId, CustomerBlacklistRequest pendingRequest, BlacklistDecisionDto decision) {
        if (!pendingRequest.isPending()) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request has already been decided.");
        }
        if (makerIsReviewingOwnRequest(pendingRequest)) {
            return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
        }
        return persistDecision(requestId, pendingRequest, decision);
    }

    private APIResponder<CustomerBlacklistRequestDto> persistDecision(Long requestId, CustomerBlacklistRequest pendingRequest, BlacklistDecisionDto decision) {
        String previousAuditValue = pendingRequest.toAuditTrailDetail();
        Optional<CustomerBlacklistRequest> decidedRequest = updatePendingRequest(requestId, decision);
        if (decidedRequest.isEmpty()) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request has already been decided.");
        }

        CustomerBlacklistRequest request = decidedRequest.get();
        String outcome = decisionMessage(request, decision);
        audit(username -> decisionAudit(username, request, outcome, previousAuditValue));
        notifyMaker(request, decisionNotification(request, decision));
        return APIResponder.ok(outcome, dtoWithCustomerDetails(request));
    }

    private Optional<CustomerBlacklistRequest> updatePendingRequest(Long requestId, BlacklistDecisionDto decision) {
        int updatedRows = blacklistRequestRepository.updatePendingDecision(requestId, decision.getStatus(),
         AccessControlUtils.getCurrentUsername(), decision.getRemarks(), BlacklistRequestStatus.PENDING);
        if (updatedRows == 0) {
            return Optional.empty();
        }
        return Optional.of(reloadRequest(requestId));
    }

    private CustomerBlacklistRequest reloadRequest(Long requestId) {
        return blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .orElseThrow(() -> new IllegalStateException("Failed to reload blacklist request " + requestId + " after a successful update"));
    }

    private boolean makerIsReviewingOwnRequest(CustomerBlacklistRequest request) {
        return AccessControlUtils.isSameUser(request.getCreatedBy());
    }

    private APIResponder<CustomerBlacklistRequestDto> requestNotFound(Long requestId) {
        return APIResponder.error(HttpStatus.NOT_FOUND, "Blacklist request not found with ID: " + requestId);
    }

    private APIResponder<List<BlacklistRevisionDto>> trailRequestNotFound(Long requestId) {
        return APIResponder.error(HttpStatus.NOT_FOUND, "Blacklist request not found with ID: " + requestId);
    }

    @Override
    public APIResponder<CustomerBlacklistRequestDto> requestRevision(Long requestId, BlacklistRevisionRequestDto revision) {
        return handledAPIResponse(() -> blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> applyRevisionRequest(requestId, request, revision))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    private APIResponder<CustomerBlacklistRequestDto> applyRevisionRequest(Long requestId, CustomerBlacklistRequest request, BlacklistRevisionRequestDto revision) {
        if (!request.isPending()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Only a pending request can be sent back for revision.");
        }
        if (makerIsReviewingOwnRequest(request)) {
            return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
        }
        String previousAuditValue = request.toAuditTrailDetail();
        int updatedRows = blacklistRequestRepository.updatePendingDecision(requestId, BlacklistRequestStatus.REVISION_REQUESTED,
         AccessControlUtils.getCurrentUsername(), revision.getRemarks(), BlacklistRequestStatus.PENDING);
        if (updatedRows == 0) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request is no longer pending.");
        }

        CustomerBlacklistRequest revisedRequest = reloadRequest(requestId);
        recordRevision(revisedRequest);
        String outcome = revisionMessage(revisedRequest);
        audit(username -> decisionAudit(username, revisedRequest, outcome, previousAuditValue));
        notifyMaker(revisedRequest, revisionNotification(revisedRequest));
        return APIResponder.ok(outcome, dtoWithCustomerDetails(revisedRequest));
    }

    @Override
    public APIResponder<CustomerBlacklistRequestDto> resubmitAttachment(Long requestId, ResubmitAttachmentDto request) {
        return handledAPIResponse(() -> blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(existing -> applyResubmission(requestId, existing, request.getAttachmentFileId()))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    private APIResponder<CustomerBlacklistRequestDto> applyResubmission(Long requestId, CustomerBlacklistRequest request, Long attachmentFileId) {
        if (!request.isAwaitingRevision()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Only a request awaiting revision can have its attachment re-uploaded.");
        }
        String reviewingChecker = request.getReviewedBy();
        String revisionRemarks = request.getRemarks();
        if (revisionRemarks == null || revisionRemarks.isBlank()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Revision remarks are required before attachment re-upload.");
        }
        String previousAuditValue = request.toAuditTrailDetail();
        MediaUploadResponse media = mediaServiceClient.getMediaById(attachmentFileId);
        int updatedRows = blacklistRequestRepository.updateResubmittedEvidence(requestId, BlacklistRequestStatus.PENDING,
         attachmentFileId, media.getUrl(), BlacklistRequestStatus.REVISION_REQUESTED);
        if (updatedRows == 0) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request is no longer awaiting revision.");
        }

        CustomerBlacklistRequest resubmittedRequest = reloadRequest(requestId);
        recordRevision(resubmittedRequest, revisionRemarks);
        String outcome = resubmittedMessage(resubmittedRequest);
        audit(username -> decisionAudit(username, resubmittedRequest, outcome, previousAuditValue));
        notify(reviewingChecker, resubmittedRequest, resubmittedNotification(resubmittedRequest));
        return APIResponder.ok(outcome, dtoWithCustomerDetails(resubmittedRequest));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<CustomerBlacklistRequestDto> fetchRequest(Long requestId) {
        return handledAPIResponse(() -> blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> APIResponder.ok("Request fetched successfully", dtoWithCustomerDetails(request)))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<List<BlacklistRevisionDto>> fetchRequestTrail(Long requestId) {
        return handledAPIResponse(() -> blacklistRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> {
             List<BlacklistRevisionDto> trail = blacklistRevisionRepository.findByRequestIdAndDeletedAtIsNullOrderByIdDesc(requestId)
              .stream()
              .map(CustomerBlacklistRevision::toDTO)
              .toList();
             return APIResponder.ok("Blacklist request trail fetched successfully", trail);
         })
         .orElseGet(() -> trailRequestNotFound(requestId)));
    }

    private void recordRevision(CustomerBlacklistRequest request) {
        recordRevision(request, request.getRemarks());
    }

    private void recordRevision(CustomerBlacklistRequest request, String remarks) {
        blacklistRevisionRepository.save(CustomerBlacklistRevision.builder()
         .requestId(request.getId())
         .status(request.getStatus())
         .remarks(remarks)
         .fileId(request.getFileId())
         .fileUrl(request.getFileUrl())
         .revisedBy(AccessControlUtils.getCurrentUsername())
         .build());
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistRequests(HttpServletRequest request) {
        return fetchRequests(BlacklistRequestType.BLACKLIST, request);
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchWhitelistRequests(HttpServletRequest request) {
        return fetchRequests(BlacklistRequestType.WHITELIST, request);
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchBlacklistedCustomers(HttpServletRequest request) {
        return fetchRestricted(request, "Blacklisted customers fetched successfully",
         queryParams -> blacklistRequestRepository.findCurrentlyBlacklisted(
          BlacklistRequestType.BLACKLIST,
          BlacklistRequestType.WHITELIST,
          BlacklistRequestStatus.APPROVED,
          BlacklistRequestStatus.REJECTED,
          queryParams.toPageable()));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingBlacklistCustomers(HttpServletRequest request) {
        return fetchRestricted(request, "Pending blacklist customers fetched successfully",
         queryParams -> blacklistRequestRepository.findLatestPendingByRequestType(
          BlacklistRequestType.BLACKLIST,
          BlacklistRequestStatus.PENDING,
          queryParams.toPageable()));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerBlacklistRequestDto> fetchPendingWhitelistCustomers(HttpServletRequest request) {
        return fetchRestricted(request, "Pending whitelist customers fetched successfully",
         queryParams -> blacklistRequestRepository.findLatestPendingByRequestType(
          BlacklistRequestType.WHITELIST,
          BlacklistRequestStatus.PENDING,
          queryParams.toPageable()));
    }

    private APIResponder.Paginated<CustomerBlacklistRequestDto> fetchRestricted(HttpServletRequest request, String message, Function<RequestQueryParams, Page<CustomerBlacklistRequest>> query) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams queryParams = RequestQueryParams.fromRequest(request);
            Page<CustomerBlacklistRequest> requests = query.apply(queryParams);
            return APIResponder.ok(message, queryParams.toPaginatedData(requests, dtoWithCustomerDetailsMapper(requests.getContent())));
        });
    }

    private APIResponder.Paginated<CustomerBlacklistRequestDto> fetchRequests(BlacklistRequestType requestType, HttpServletRequest servletRequest) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams queryParams = RequestQueryParams.fromRequest(servletRequest);
            Page<CustomerBlacklistRequest> requests = blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(requestType, queryParams.toPageable());
            return APIResponder.ok(fetchedMessage(requestType), queryParams.toPaginatedData(requests, dtoWithCustomerDetailsMapper(requests.getContent())));
        });
    }

    private Function<CustomerBlacklistRequest, CustomerBlacklistRequestDto> dtoWithCustomerDetailsMapper(List<CustomerBlacklistRequest> pageContent) {
        Map<Long, BlacklistCustomerDetails> customerDetails = customerDetailsResolver.detailsByRequestId(pageContent);
        Map<Long, CustomerBlacklistRevision> latestResubmissions = latestResubmissionsByRequestId(pageContent);
        return request -> dtoWithCustomerDetails(request, customerDetails, latestResubmissions);
    }

    private CustomerBlacklistRequestDto dtoWithCustomerDetails(CustomerBlacklistRequest request) {
        List<CustomerBlacklistRequest> requests = List.of(request);
        return dtoWithCustomerDetails(
         request,
         customerDetailsResolver.detailsByRequestId(requests),
         latestResubmissionsByRequestId(requests)
        );
    }

    private CustomerBlacklistRequestDto dtoWithCustomerDetails(CustomerBlacklistRequest request, Map<Long, BlacklistCustomerDetails> customerDetails,
                                                               Map<Long, CustomerBlacklistRevision> latestResubmissions) {
        CustomerBlacklistRequestDto dto = request.toDTO();
        BlacklistCustomerDetails details = customerDetails.get(request.getId());
        if (details != null) {
            dto.setName(details.name());
            dto.setReference(details.reference());
        }
        CustomerBlacklistRevision latestResubmission = latestResubmissions.get(request.getId());
        if (latestResubmission != null) {
            dto.setResubmittedBy(latestResubmission.getRevisedBy());
            dto.setResubmittedAt(DateFormatter.formatToDateTime(latestResubmission.getCreatedAt()));
        }
        return dto;
    }

    private Map<Long, CustomerBlacklistRevision> latestResubmissionsByRequestId(List<CustomerBlacklistRequest> requests) {
        List<Long> requestIds = requests.stream()
         .map(CustomerBlacklistRequest::getId)
         .toList();
        if (requestIds.isEmpty()) {
            return Map.of();
        }
        return blacklistRevisionRepository.findLatestByRequestIdsAndStatus(requestIds, BlacklistRequestStatus.PENDING)
         .stream()
         .collect(Collectors.toMap(CustomerBlacklistRevision::getRequestId, Function.identity()));
    }

    @Override
    public APIResponder<CustomerBlacklistRequestDto> createBlacklistRequest(CreateBlacklistRequestDto request) {
        return handledAPIResponse(() -> raiseRequest(BlacklistRequestType.BLACKLIST, request));
    }

    @Override
    public APIResponder<CustomerBlacklistRequestDto> createWhitelistRequest(CreateBlacklistRequestDto request) {
        return handledAPIResponse(() -> raiseRequest(BlacklistRequestType.WHITELIST, request));
    }

    private APIResponder<CustomerBlacklistRequestDto> raiseRequest(BlacklistRequestType requestType, CreateBlacklistRequestDto request) {
        Optional<APIResponder<CustomerBlacklistRequestDto>> customerMissing = customerNotFoundError(request.getCustomerType(), request.getCustomerId());
        if (customerMissing.isPresent()) {
            return customerMissing.get();
        }
        Optional<CustomerStatus> currentRestriction = restrictionResolver.restrictionOf(request.getCustomerId(), request.getCustomerType());
        return raiseFor(requestType, currentRestriction, request.toModel(requestType), request.getAttachmentFileId());
    }

    private Optional<APIResponder<CustomerBlacklistRequestDto>> customerNotFoundError(BlacklistCustomerType customerType, Long customerId) {
        boolean exists = switch (customerType) {
            case GROUP -> groupRepository.findByIdForRestrictionUpdate(customerId).isPresent();
            case ORGANIZATION -> organizationRepository.findByIdForRestrictionUpdate(customerId).isPresent();
            case INDIVIDUAL, NON_INDIVIDUAL, FOREIGNER ->
             customerRepository.findByIdForRestrictionUpdate(customerId).isPresent();
        };
        return exists ? Optional.empty()
         : Optional.of(APIResponder.error(HttpStatus.NOT_FOUND, customerTypeLabel(customerType) + " not found with ID: " + customerId));
    }

    private String customerTypeLabel(BlacklistCustomerType customerType) {
        return switch (customerType) {
            case GROUP -> "Group";
            case ORGANIZATION -> "Organisation";
            case INDIVIDUAL, NON_INDIVIDUAL, FOREIGNER -> "Customer";
        };
    }

    private String initiationRefusalMessage(BlacklistRequestType requestType) {
        return BlacklistRequestType.WHITELIST.equals(requestType) ? "Only a blacklisted customer can be whitelisted." : "Customer already has an active blacklist restriction or pending request.";
    }

    private String reasonRefusalMessage(BlacklistRequestType requestType) {
        return BlacklistRequestType.WHITELIST.equals(requestType) ? "A whitelist request requires a whitelist reason such as REVIEW_COMPLETED." : "A blacklist request requires a blacklist reason such as FRAUD or ILLEGAL_ACTIVITY.";
    }

    private APIResponder<CustomerBlacklistRequestDto> raiseFor(BlacklistRequestType requestType, Optional<CustomerStatus> currentRestriction, CustomerBlacklistRequest pendingRequest, Long attachmentFileId) {
        if (!pendingRequest.getReason().appliesTo(requestType)) {
            return APIResponder.error(HttpStatus.BAD_REQUEST, reasonRefusalMessage(requestType));
        }
        if (!currentRestriction.equals(requestType.requiredRestrictionToInitiate())) {
            return APIResponder.error(HttpStatus.CONFLICT, initiationRefusalMessage(requestType));
        }

        applyAttachment(pendingRequest, attachmentFileId);
        CustomerBlacklistRequest raised = blacklistRequestRepository.saveAndFlush(pendingRequest);
        audit(username -> AuditTrailRequest.create(username, raised, submittedMessage(requestType)));
        notifyMaker(raised, submittedMessage(requestType));
        notifyCheckerAudience(raised, checkerReviewMessage(requestType));
        return APIResponder.ok(submittedMessage(requestType), dtoWithCustomerDetails(raised));
    }

    private void applyAttachment(CustomerBlacklistRequest request, Long attachmentFileId) {
        if (attachmentFileId == null) {
            return;
        }
        MediaUploadResponse media = mediaServiceClient.getMediaById(attachmentFileId);
        request.setFileId(attachmentFileId);
        request.setFileUrl(media.getUrl());
    }

    private void notifyMaker(CustomerBlacklistRequest request, String message) {
        notify(request.getCreatedBy(), request, message);
    }

    private void notifyCheckerAudience(CustomerBlacklistRequest request, String message) {
        Map<String, Object> metadata = notificationMetadata(request);
        metadata.put("audience", NOTIFICATION_AUDIENCE_CHECKER);
        publishNotification(CHECKER_NOTIFICATION_AUDIENCE, request, message, metadata);
    }

    private void notify(String recipient, CustomerBlacklistRequest request, String message) {
        publishNotification(recipient, request, message, notificationMetadata(request));
    }

    private void publishNotification(String recipient, CustomerBlacklistRequest request, String message, Map<String, Object> metadata) {
        String label = requestTypeLabel(request.getRequestType()) + " Request";
        eventPublisher.publishEvent(new SendInAppEvent(recipient, label, message, InAppNotificationType.CUSTOMER, metadata));
    }

    private Map<String, Object> notificationMetadata(CustomerBlacklistRequest request) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("requestId", request.getId());
        metadata.put("requestStatus", request.getStatus() == null ? null : request.getStatus().name());
        return metadata;
    }

    private String submittedMessage(BlacklistRequestType requestType) {
        return requestTypeLabel(requestType) + " request submitted successfully";
    }

    private String checkerReviewMessage(BlacklistRequestType requestType) {
        return "A " + requestTypeLabel(requestType).toLowerCase(Locale.ROOT) + " request awaits your review";
    }

    private String fetchedMessage(BlacklistRequestType requestType) {
        return requestTypeLabel(requestType) + " requests fetched successfully";
    }

    private String decisionMessage(CustomerBlacklistRequest request, BlacklistDecisionDto decision) {
        return requestTypeLabel(request.getRequestType()) + (decision.isApproval() ? " request approved successfully" : " request rejected successfully");
    }

    private String decisionNotification(CustomerBlacklistRequest request, BlacklistDecisionDto decision) {
        String requestTypeName = requestTypeLabel(request.getRequestType()).toLowerCase(Locale.ROOT);
        if (decision.isApproval()) {
            return REQUEST_OWNER_PREFIX + requestTypeName + " request has been approved.";
        }
        return REQUEST_OWNER_PREFIX + requestTypeName + " request has been rejected. Please review the remarks.";
    }

    private String revisionMessage(CustomerBlacklistRequest request) {
        return requestTypeLabel(request.getRequestType()) + " request sent back for revision";
    }

    private String revisionNotification(CustomerBlacklistRequest request) {
        return REQUEST_OWNER_PREFIX + requestTypeLabel(request.getRequestType()).toLowerCase(Locale.ROOT) + " request needs revision. Please review the remarks and re-upload the attachment.";
    }

    private String resubmittedMessage(CustomerBlacklistRequest request) {
        return requestTypeLabel(request.getRequestType()) + " attachment re-uploaded for review";
    }

    private String resubmittedNotification(CustomerBlacklistRequest request) {
        return "The " + requestTypeLabel(request.getRequestType()).toLowerCase(Locale.ROOT) + " request attachment has been re-uploaded and awaits your review.";
    }

    private String requestTypeLabel(BlacklistRequestType requestType) {
        return switch (requestType) {
            case BLACKLIST -> "Blacklist";
            case WHITELIST -> "Whitelist";
        };
    }

    private AuditTrailRequest decisionAudit(String username, CustomerBlacklistRequest decidedRequest, String outcome, String previousAuditValue) {
        AuditTrailRequest auditTrailRequest = AuditTrailRequest.update(username, decidedRequest, outcome, decidedRequest);
        auditTrailRequest.setOldValue(previousAuditValue);
        return auditTrailRequest;
    }
}
