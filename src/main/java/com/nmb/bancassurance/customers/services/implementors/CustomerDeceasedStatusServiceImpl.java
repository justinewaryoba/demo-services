package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.CustomerDeceasedStatusBaseComponent;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.dtos.CustomerDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.DeceasedStatusRevisionDto;
import com.nmb.bancassurance.customers.dtos.RequestQueryParams;
import com.nmb.bancassurance.customers.dtos.request.*;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.enumeration.InAppNotificationType;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventPayload;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRequest;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRevision;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRevisionRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.services.CustomerDeceasedStatusService;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.dtos.AuditTrailRequest;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class CustomerDeceasedStatusServiceImpl extends BaseServiceImplementor implements CustomerDeceasedStatusService {
    private static final String CHECKER_NOTIFICATION_AUDIENCE = PermissionValues.UPDATE_CUSTOMER_CHECKER;
    private static final String NOTIFICATION_AUDIENCE_CHECKER = "CHECKER";
    private static final String NOTIFICATION_TITLE = "Customer Deceased Status";
    private static final String AUTOMATIC_ACTOR = "SYSTEM";

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CustomerDeceasedStatusRequestRepository deceasedStatusRequestRepository;
    private final CustomerDeceasedStatusRevisionRepository deceasedStatusRevisionRepository;
    private final MediaServiceClient mediaServiceClient;
    private final ApplicationEventPublisher eventPublisher;

    public CustomerDeceasedStatusServiceImpl(CustomerDeceasedStatusBaseComponent component) {
        super(component.getBaseServiceComponent());
        this.customerRepository = component.getCustomerRepository();
        this.accountRepository = component.getAccountRepository();
        this.deceasedStatusRequestRepository = component.getDeceasedStatusRequestRepository();
        this.deceasedStatusRevisionRepository = component.getDeceasedStatusRevisionRepository();
        this.mediaServiceClient = component.getMediaServiceClient();
        this.eventPublisher = component.getEventPublisher();
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> submitMarkRequest(Long customerId, CreateDeceasedStatusRequestDto request) {
        return handledAPIResponse(() -> submitManualRequest(customerId, DeceasedStatusAction.MARK_DECEASED, request));
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> submitReversalRequest(Long customerId, CreateDeceasedStatusRequestDto request) {
        return handledAPIResponse(() -> submitManualRequest(customerId, DeceasedStatusAction.REVERSE_DECEASED, request));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> submitManualRequest(Long customerId, DeceasedStatusAction action, CreateDeceasedStatusRequestDto request) {
        return resolveEvidence(request.getAttachmentFileId())
         .map(evidence -> createManualRequest(customerId, action, request.getReason(), request.getAccountNumber(), evidence))
         .orElseGet(() -> evidenceNotFound(request.getAttachmentFileId()));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> createManualRequest(Long customerId, DeceasedStatusAction action, String reason, String accountNumber, MediaUploadResponse evidence) {
        Customer customer = findCustomerForUpdate(customerId);
        if (hasUnownedAccountNumber(accountNumber, customerId)) {
            return APIResponder.error(HttpStatus.BAD_REQUEST, accountRejectionMessage(accountNumber, customerId));
        }
        if (customer.isDeceased() != action.requiresCurrentDeceasedStatus()) {
            return APIResponder.error(HttpStatus.CONFLICT, invalidSubmissionMessage(action));
        }
        if (hasOpenRequest(customer)) {
            return APIResponder.error(HttpStatus.CONFLICT, "A deceased-status request is already in progress for this customer.");
        }

        CustomerDeceasedStatusRequest pendingRequest = CustomerDeceasedStatusRequest.builder()
         .customer(customer)
         .action(action)
         .source(DeceasedStatusRequestSource.MANUAL)
         .status(DeceasedStatusRequestStatus.PENDING)
         .fileId(evidence.getId())
         .fileUrl(evidence.getUrl())
         .reason(reason)
         .accountNumber(accountNumber)
         .createdBy(AccessControlUtils.getCurrentUsername())
         .build();
        CustomerDeceasedStatusRequest savedRequest = deceasedStatusRequestRepository.saveAndFlush(pendingRequest);
        String message = submittedMessage(action);
        audit(username -> AuditTrailRequest.create(username, savedRequest, message));
        notifyRequester(savedRequest, message);
        notifyCheckerAudience(savedRequest, checkerReviewMessage(action));
        return APIResponder.ok(message, dtoWithLatestResubmission(savedRequest));
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> markDeceasedAutomatically(Long customerId, AutomaticDeceasedStatusRequestDto request) {
        return handledAPIResponse(() -> automaticRequestValidationError(request)
         .orElseGet(() -> alreadyRecordedAutomaticResponse(customerId, request.getSourceReference())
          .orElseGet(() -> createAutomaticRecord(customerId, request))));
    }

    @Override
    public void markDeceasedFromEvent(PolicyClaimEventPayload payload) {
        if (payload == null || payload.customerId() == null || payload.policyHolderDeathProofFileId() == null
                || payload.claimNumber() == null || payload.claimNumber().isBlank()) {
            return;
        }
        Long customerId = payload.customerId();
        String claimNumber = payload.claimNumber();

        Optional<MediaUploadResponse> evidence = resolveEvidence(payload.policyHolderDeathProofFileId());

        if (evidence.isEmpty()) {
            log.error("Cannot mark customer {} deceased for claim {}: death proof {} was not found", customerId, claimNumber, payload.policyHolderDeathProofFileId());
            return;
        }
        markCustomerDeceasedAutomatically(customerId, claimNumber, "Death benefit claim " + claimNumber + " was settled and closed", evidence.get());
        log.info("Customer {} marked deceased from settled claim {}", customerId, claimNumber);
    }

    private boolean hasUnownedAccountNumber(String accountNumber, Long customerId) {
        return accountNumber != null && !accountNumber.isBlank() && !accountRepository.existsActiveCustomerAccount(accountNumber, customerId);
    }

    private String accountRejectionMessage(String accountNumber, Long customerId) {
        return accountRepository.existsActiveAccountOwnedByAnotherCustomer(accountNumber, customerId) ? "Account number belongs to another customer." : "Account number does not belong to this customer.";
    }

    private Optional<APIResponder<CustomerDeceasedStatusRequestDto>> automaticRequestValidationError(AutomaticDeceasedStatusRequestDto request) {
        if (request.getSourceReference() == null || request.getSourceReference().isBlank()) {
            return Optional.of(APIResponder.error(HttpStatus.BAD_REQUEST, "Source reference is required."));
        }
        return Optional.empty();
    }

    private Optional<APIResponder<CustomerDeceasedStatusRequestDto>> alreadyRecordedAutomaticResponse(Long customerId, String sourceReference) {
        return findAlreadyRecordedAutomaticRequest(customerId, sourceReference)
         .map(existing -> APIResponder.ok("Customer deceased status already recorded for this reference", dtoWithLatestResubmission(existing)));
    }

    private Optional<CustomerDeceasedStatusRequest> findAlreadyRecordedAutomaticRequest(Long customerId, String sourceReference) {
        return deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         customerId, DeceasedStatusRequestSource.AUTOMATIC, sourceReference);
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> createAutomaticRecord(Long customerId, AutomaticDeceasedStatusRequestDto request) {
        return resolveEvidence(request.getAttachmentFileId())
         .map(evidence -> markCustomerDeceasedAutomatically(customerId, request.getSourceReference(), request.getReason(), evidence))
         .orElseGet(() -> evidenceNotFound(request.getAttachmentFileId()));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> markCustomerDeceasedAutomatically(Long customerId, String sourceReference, String reason, MediaUploadResponse evidence) {
        Customer customer = findCustomerForUpdate(customerId);
        Optional<CustomerDeceasedStatusRequest> existingRequest = findAlreadyRecordedAutomaticRequest(customerId, sourceReference);
        if (existingRequest.isPresent()) {
            return APIResponder.ok("Customer deceased status already recorded for this reference", dtoWithLatestResubmission(existingRequest.get()));
        }

        String actor = Objects.requireNonNullElse(AccessControlUtils.getCurrentUsername(), AUTOMATIC_ACTOR);
        supersedeOpenManualRequests(customer, actor);
        if (customer.isDeceased()) {
            return alreadyDeceased(customer);
        }

        CustomerDeceasedStatusRequest request = CustomerDeceasedStatusRequest.builder()
         .customer(customer)
         .action(DeceasedStatusAction.MARK_DECEASED)
         .source(DeceasedStatusRequestSource.AUTOMATIC)
         .status(DeceasedStatusRequestStatus.APPROVED)
         .fileId(evidence.getId())
         .fileUrl(evidence.getUrl())
         .sourceReference(sourceReference)
         .reason(reason)
         .createdBy(actor)
         .build();
        CustomerDeceasedStatusRequest savedRequest = deceasedStatusRequestRepository.saveAndFlush(request);
        customer.setIsDeceased(Boolean.TRUE);
        customerRepository.save(customer);

        String message = "Customer marked deceased automatically";
        auditAutomaticMarking(username -> AuditTrailRequest.create(username, savedRequest, message));
        notifyRequester(savedRequest, message);
        return APIResponder.ok(message, dtoWithLatestResubmission(savedRequest));
    }

    private void auditAutomaticMarking(Auditor auditor) {
        try {
            audit(auditor);
        } catch (IllegalStateException e) {
            log.warn("Audit trail skipped for an automatic deceased marking outside a request thread: {}", e.getMessage());
        }
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> alreadyDeceased(Customer customer) {
        CustomerDeceasedStatusRequest establishingRequest = deceasedStatusRequestRepository.findFirstByCustomerAndActionAndStatusAndDeletedAtIsNullOrderByIdDesc(customer, DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED)
         .orElseThrow(() -> new IllegalStateException("Customer is marked deceased but has no approved marking request: " + customer.getId()));
        return APIResponder.ok("Customer is already marked deceased", establishingRequest.toDTO());
    }

    private void supersedeOpenManualRequests(Customer customer, String actor) {
        List<CustomerDeceasedStatusRequest> openRequests = deceasedStatusRequestRepository.findByCustomerAndStatusInAndDeletedAtIsNull(customer, DeceasedStatusRequestStatus.OPEN_STATUSES);
        for (CustomerDeceasedStatusRequest openRequest : openRequests) {
            String previousAuditValue = openRequest.toAuditTrailDetail();
            openRequest.setStatus(DeceasedStatusRequestStatus.REJECTED);
            openRequest.setReviewedBy(actor);
            openRequest.setRemarks("Superseded by an automatic deceased marking.");
            String message = rejectionMessage(openRequest.getAction());
            auditAutomaticMarking(username -> updateAudit(username, openRequest, message, previousAuditValue));
            notifyRequester(openRequest, message);
        }
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> decideRequest(Long requestId, DeceasedStatusDecisionDto decision) {
        return handledAPIResponse(() -> decisionValidationError(decision)
         .orElseGet(() -> decideExistingRequest(requestId, decision)));
    }

    private Optional<APIResponder<CustomerDeceasedStatusRequestDto>> decisionValidationError(DeceasedStatusDecisionDto decision) {
        if (decision.isNotADecision()) {
            return Optional.of(APIResponder.error(HttpStatus.BAD_REQUEST, "A decision must be either APPROVED or REJECTED."));
        }
        if (decision.isMissingRejectionRemarks()) {
            return Optional.of(APIResponder.error(HttpStatus.BAD_REQUEST, "Remarks are required when rejecting a request."));
        }
        return Optional.empty();
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> decideExistingRequest(Long requestId, DeceasedStatusDecisionDto decision) {
        return deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> decidePendingRequest(requestId, request, decision))
         .orElseGet(() -> requestNotFound(requestId));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> decidePendingRequest(Long requestId, CustomerDeceasedStatusRequest pendingRequest, DeceasedStatusDecisionDto decision) {
        if (!pendingRequest.isPending()) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request has already been decided.");
        }
        if (makerIsReviewingOwnRequest(pendingRequest)) {
            return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
        }

        Customer customer = findCustomerForUpdate(pendingRequest.getCustomer().getId());
        if (decision.isApproval() && customer.isDeceased() != pendingRequest.getAction().requiresCurrentDeceasedStatus()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Customer deceased status has changed since this request was submitted.");
        }

        int updatedRows = deceasedStatusRequestRepository.updatePendingDecision(requestId, decision.getStatus(), AccessControlUtils.getCurrentUsername(), decision.getRemarks(), DeceasedStatusRequestStatus.PENDING);
        if (updatedRows == 0) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request has already been decided.");
        }

        CustomerDeceasedStatusRequest decidedRequest = reloadRequest(requestId);
        if (decision.isApproval()) {
            customer.setIsDeceased(decidedRequest.getAction().resultingDeceasedStatus());
            customerRepository.save(customer);
        }

        String message = decisionMessage(decidedRequest, decision);
        String previousAuditValue = pendingRequest.toAuditTrailDetail();
        audit(username -> updateAudit(username, decidedRequest, message, previousAuditValue));
        notifyRequester(decidedRequest, message);
        return APIResponder.ok(message, dtoWithLatestResubmission(decidedRequest));
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> requestRevision(Long requestId, DeceasedStatusRevisionRequestDto revision) {
        return handledAPIResponse(() -> deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> applyRevisionRequest(requestId, request, revision))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> applyRevisionRequest(Long requestId, CustomerDeceasedStatusRequest request, DeceasedStatusRevisionRequestDto revision) {
        if (!request.isPending()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Only a pending request can be sent back for revision.");
        }
        if (makerIsReviewingOwnRequest(request)) {
            return APIResponder.error(HttpStatus.FORBIDDEN, "Checker must be different from maker.");
        }

        String previousAuditValue = request.toAuditTrailDetail();
        int updatedRows = deceasedStatusRequestRepository.updatePendingDecision(requestId, DeceasedStatusRequestStatus.REVISION_REQUESTED, AccessControlUtils.getCurrentUsername(), revision.getRemarks(), DeceasedStatusRequestStatus.PENDING);
        if (updatedRows == 0) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request is no longer pending.");
        }

        CustomerDeceasedStatusRequest revisedRequest = reloadRequest(requestId);
        recordRevision(revisedRequest);
        String message = revisionRequestedMessage(revisedRequest.getAction());
        audit(username -> updateAudit(username, revisedRequest, message, previousAuditValue));
        notifyRequester(revisedRequest, message);
        return APIResponder.ok(message, dtoWithLatestResubmission(revisedRequest));
    }

    @Override
    public APIResponder<CustomerDeceasedStatusRequestDto> resubmitAttachment(Long requestId, ResubmitAttachmentDto request) {
        return handledAPIResponse(() -> deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(existing -> applyResubmission(requestId, existing, request.getAttachmentFileId()))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> applyResubmission(Long requestId, CustomerDeceasedStatusRequest request, Long attachmentFileId) {
        if (!request.isAwaitingRevision()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Only a request awaiting revision can have its attachment re-uploaded.");
        }
        return resolveEvidence(attachmentFileId)
         .map(evidence -> applyResubmittedEvidence(requestId, request, evidence))
         .orElseGet(() -> evidenceNotFound(attachmentFileId));
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> applyResubmittedEvidence(Long requestId, CustomerDeceasedStatusRequest request, MediaUploadResponse evidence) {
        if (request.getRemarks() == null || request.getRemarks().isBlank()) {
            return APIResponder.error(HttpStatus.CONFLICT, "Revision remarks are required before attachment re-upload.");
        }
        String previousAuditValue = request.toAuditTrailDetail();
        int updatedRows = deceasedStatusRequestRepository.updateResubmittedEvidence(requestId, DeceasedStatusRequestStatus.PENDING, evidence.getId(), evidence.getUrl(), DeceasedStatusRequestStatus.REVISION_REQUESTED);
        if (updatedRows == 0) {
            return APIResponder.error(HttpStatus.CONFLICT, "This request is no longer awaiting revision.");
        }

        CustomerDeceasedStatusRequest resubmittedRequest = reloadRequest(requestId);
        recordRevision(resubmittedRequest, request.getRemarks());
        String message = resubmittedMessage(resubmittedRequest.getAction());
        audit(username -> updateAudit(username, resubmittedRequest, message, previousAuditValue));
        notifyReviewingChecker(resubmittedRequest, message);
        return APIResponder.ok(message, dtoWithLatestResubmission(resubmittedRequest));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<CustomerDeceasedStatusRequestDto> fetchRequest(Long requestId) {
        return handledAPIResponse(() -> deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> APIResponder.ok("Deceased-status request fetched successfully", dtoWithLatestResubmission(request)))
         .orElseGet(() -> requestNotFound(requestId)));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder<List<DeceasedStatusRevisionDto>> fetchRequestTrail(Long requestId) {
        return handledAPIResponse(() -> deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .map(request -> {
             List<DeceasedStatusRevisionDto> trail = deceasedStatusRevisionRepository.findByRequestIdAndDeletedAtIsNullOrderByIdDesc(requestId)
              .stream()
              .map(CustomerDeceasedStatusRevision::toDTO)
              .toList();
             return APIResponder.ok("Deceased-status request trail fetched successfully", trail);
         })
         .orElseGet(() -> trailRequestNotFound(requestId)));
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingMarkRequests(HttpServletRequest request) {
        return fetchPendingRequestsByAction(request, DeceasedStatusAction.MARK_DECEASED, "Pending deceased requests fetched successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingReversalRequests(HttpServletRequest request) {
        return fetchPendingRequestsByAction(request, DeceasedStatusAction.REVERSE_DECEASED, "Pending deceased reversal requests fetched successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchDeceasedCustomers(HttpServletRequest request) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams queryParams = RequestQueryParams.fromRequest(request);
            Page<CustomerDeceasedStatusRequest> deceasedCustomers = deceasedStatusRequestRepository.findCurrentlyDeceased(DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED, queryParams.toPageable());
            return APIResponder.ok("Deceased customers fetched successfully",
             queryParams.toPaginatedData(deceasedCustomers, dtoWithLatestResubmissionMapper(deceasedCustomers.getContent())));
        });
    }

    private APIResponder.Paginated<CustomerDeceasedStatusRequestDto> fetchPendingRequestsByAction(HttpServletRequest request, DeceasedStatusAction action, String message) {
        return paginatedAPIResponse(() -> {
            RequestQueryParams queryParams = RequestQueryParams.fromRequest(request);
            Page<CustomerDeceasedStatusRequest> pendingRequests = pendingRequestsFor(queryParams, action);
            return APIResponder.ok(message,
             queryParams.toPaginatedData(pendingRequests, dtoWithLatestResubmissionMapper(pendingRequests.getContent())));
        });
    }

    private Page<CustomerDeceasedStatusRequest> pendingRequestsFor(RequestQueryParams queryParams, DeceasedStatusAction action) {
        return deceasedStatusRequestRepository.findByStatusInAndActionAndDeletedAtIsNull(
         DeceasedStatusRequestStatus.OPEN_STATUSES, action, queryParams.toPageable());
    }

    private Function<CustomerDeceasedStatusRequest, CustomerDeceasedStatusRequestDto> dtoWithLatestResubmissionMapper(List<CustomerDeceasedStatusRequest> requests) {
        Map<Long, CustomerDeceasedStatusRevision> latestResubmissions = latestResubmissionsByRequestId(requests);
        return request -> dtoWithLatestResubmission(request, latestResubmissions);
    }

    private CustomerDeceasedStatusRequestDto dtoWithLatestResubmission(CustomerDeceasedStatusRequest request) {
        List<CustomerDeceasedStatusRequest> requests = List.of(request);
        return dtoWithLatestResubmission(request, latestResubmissionsByRequestId(requests));
    }

    private CustomerDeceasedStatusRequestDto dtoWithLatestResubmission(CustomerDeceasedStatusRequest request,
                                                                       Map<Long, CustomerDeceasedStatusRevision> latestResubmissions) {
        CustomerDeceasedStatusRequestDto dto = request.toDTO();
        CustomerDeceasedStatusRevision latestResubmission = latestResubmissions.get(request.getId());
        if (latestResubmission != null) {
            dto.setResubmittedBy(latestResubmission.getRevisedBy());
            dto.setResubmittedAt(DateFormatter.formatToDateTime(latestResubmission.getCreatedAt()));
        }
        return dto;
    }

    private Map<Long, CustomerDeceasedStatusRevision> latestResubmissionsByRequestId(List<CustomerDeceasedStatusRequest> requests) {
        List<Long> requestIds = requests.stream()
         .map(CustomerDeceasedStatusRequest::getId)
         .toList();
        if (requestIds.isEmpty()) {
            return Map.of();
        }
        return deceasedStatusRevisionRepository.findLatestByRequestIdsAndStatus(requestIds, DeceasedStatusRequestStatus.PENDING)
         .stream()
         .collect(Collectors.toMap(CustomerDeceasedStatusRevision::getRequestId, Function.identity()));
    }

    private Customer findCustomerForUpdate(Long customerId) {
        return customerRepository.findByIdForRestrictionUpdate(customerId).orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerId));
    }

    private boolean makerIsReviewingOwnRequest(CustomerDeceasedStatusRequest request) {
        return AccessControlUtils.isSameUser(request.getCreatedBy());
    }

    private CustomerDeceasedStatusRequest reloadRequest(Long requestId) {
        return deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(requestId)
         .orElseThrow(() -> new IllegalStateException("Failed to reload deceased-status request " + requestId + " after a successful update"));
    }

    private void recordRevision(CustomerDeceasedStatusRequest request) {
        recordRevision(request, request.getRemarks());
    }

    private void recordRevision(CustomerDeceasedStatusRequest request, String remarks) {
        deceasedStatusRevisionRepository.save(CustomerDeceasedStatusRevision.builder()
         .requestId(request.getId())
         .status(request.getStatus())
         .remarks(remarks)
         .fileId(request.getFileId())
         .fileUrl(request.getFileUrl())
         .revisedBy(AccessControlUtils.getCurrentUsername())
         .build());
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> requestNotFound(Long requestId) {
        return APIResponder.error(HttpStatus.NOT_FOUND, "Deceased-status request not found with ID: " + requestId);
    }

    private APIResponder<List<DeceasedStatusRevisionDto>> trailRequestNotFound(Long requestId) {
        return APIResponder.error(HttpStatus.NOT_FOUND, "Deceased-status request not found with ID: " + requestId);
    }

    private Optional<MediaUploadResponse> resolveEvidence(Long attachmentFileId) {
        MediaUploadResponse media = mediaServiceClient.getMediaById(attachmentFileId);
        if (media == null || !attachmentFileId.equals(media.getId()) || media.getUrl() == null || media.getUrl().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(media);
    }

    private APIResponder<CustomerDeceasedStatusRequestDto> evidenceNotFound(Long attachmentFileId) {
        return APIResponder.error(HttpStatus.NOT_FOUND, "Evidence attachment not found with ID: " + attachmentFileId);
    }

    private boolean hasOpenRequest(Customer customer) {
        return !deceasedStatusRequestRepository.findByCustomerAndStatusInAndDeletedAtIsNull(
         customer, DeceasedStatusRequestStatus.OPEN_STATUSES).isEmpty();
    }

    private String invalidSubmissionMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "Customer is already marked as deceased." : "Only a deceased customer can have deceased status reversed.";
    }

    private String submittedMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "Deceased-status marking request submitted successfully" : "Deceased-status reversal request submitted successfully";
    }

    private String checkerReviewMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "A deceased-status marking request awaits your review" : "A deceased-status reversal request awaits your review";
    }

    private String decisionMessage(CustomerDeceasedStatusRequest request, DeceasedStatusDecisionDto decision) {
        if (decision.isApproval()) {
            return request.getAction() == DeceasedStatusAction.MARK_DECEASED ? "Deceased-status marking request approved successfully" : "Deceased-status reversal request approved successfully";
        }
        return rejectionMessage(request.getAction());
    }

    private String rejectionMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "Deceased-status marking request rejected" : "Deceased-status reversal request rejected";
    }

    private String revisionRequestedMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "Deceased-status marking request sent back for revision" : "Deceased-status reversal request sent back for revision";
    }

    private String resubmittedMessage(DeceasedStatusAction action) {
        return action == DeceasedStatusAction.MARK_DECEASED ? "Deceased-status marking attachment re-uploaded for review" : "Deceased-status reversal attachment re-uploaded for review";
    }

    private void notifyRequester(CustomerDeceasedStatusRequest request, String message) {
        notify(request.getCreatedBy(), request, message);
    }

    private void notifyReviewingChecker(CustomerDeceasedStatusRequest request, String message) {
        notify(request.getReviewedBy(), request, message);
    }

    private void notifyCheckerAudience(CustomerDeceasedStatusRequest request, String message) {
        Map<String, Object> metadata = notificationMetadata(request);
        metadata.put("audience", NOTIFICATION_AUDIENCE_CHECKER);
        publishNotification(CHECKER_NOTIFICATION_AUDIENCE, message, metadata);
    }

    private void notify(String recipient, CustomerDeceasedStatusRequest request, String message) {
        publishNotification(recipient, message, notificationMetadata(request));
    }

    private void publishNotification(String recipient, String message, Map<String, Object> metadata) {
        eventPublisher.publishEvent(new SendInAppEvent(recipient, NOTIFICATION_TITLE, message, InAppNotificationType.CUSTOMER, metadata));
    }

    private Map<String, Object> notificationMetadata(CustomerDeceasedStatusRequest request) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("customerId", request.getCustomer().getId());
        metadata.put("requestId", request.getId());
        metadata.put("action", request.getAction().name());
        metadata.put("status", request.getStatus().name());
        return metadata;
    }

    private AuditTrailRequest updateAudit(String username, CustomerDeceasedStatusRequest request, String message, String previousAuditValue) {
        AuditTrailRequest auditTrailRequest = AuditTrailRequest.update(username, request, message, request);
        auditTrailRequest.setOldValue(previousAuditValue);
        return auditTrailRequest;
    }
}
