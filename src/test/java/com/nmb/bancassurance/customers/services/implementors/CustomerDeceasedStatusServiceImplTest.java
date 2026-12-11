package com.nmb.bancassurance.customers.services.implementors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.components.CustomerDeceasedStatusBaseComponent;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.dtos.request.AutomaticDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.events.dtos.PolicyClaimEventPayload;
import com.nmb.bancassurance.customers.dtos.request.CreateDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.DeceasedStatusRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRequest;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRevision;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRevisionRepository;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.dtos.PrincipalUser;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import com.nmb.bancassurance.shared.utilities.BusinessTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.Arrays.stream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CustomerDeceasedStatusServiceImplTest {
    private static final Long CUSTOMER_ID = 42L;
    private static final Long REQUEST_ID = 7L;
    private static final String MAKER = "maker.one";
    private static final String CHECKER = "checker.two";
    private static final String REVISION_REMARKS = "Attachment is illegible, please re-upload a clear copy";
    private static final String ACCOUNT_NUMBER = "0011223344556";

    private CustomerDeceasedStatusServiceImpl deceasedStatusService;
    private CustomerRepository customerRepository;
    private AccountRepository accountRepository;
    private CustomerDeceasedStatusRequestRepository deceasedStatusRequestRepository;
    private CustomerDeceasedStatusRevisionRepository deceasedStatusRevisionRepository;
    private MediaServiceClient mediaServiceClient;
    private ApplicationEventPublisher eventPublisher;
    private BaseServiceComponent baseServiceComponent;
    private Customer customer;

    @BeforeEach
    void setUp() {
        customerRepository = mock(CustomerRepository.class);
        accountRepository = mock(AccountRepository.class);
        deceasedStatusRequestRepository = mock(CustomerDeceasedStatusRequestRepository.class);
        deceasedStatusRevisionRepository = mock(CustomerDeceasedStatusRevisionRepository.class);
        mediaServiceClient = mock(MediaServiceClient.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        baseServiceComponent = mock(BaseServiceComponent.class);

        CustomerDeceasedStatusBaseComponent component = mock(CustomerDeceasedStatusBaseComponent.class);
        when(component.getCustomerRepository()).thenReturn(customerRepository);
        when(component.getAccountRepository()).thenReturn(accountRepository);
        when(component.getDeceasedStatusRequestRepository()).thenReturn(deceasedStatusRequestRepository);
        when(component.getDeceasedStatusRevisionRepository()).thenReturn(deceasedStatusRevisionRepository);
        when(component.getMediaServiceClient()).thenReturn(mediaServiceClient);
        when(component.getEventPublisher()).thenReturn(eventPublisher);
        when(component.getBaseServiceComponent()).thenReturn(baseServiceComponent);
        deceasedStatusService = new CustomerDeceasedStatusServiceImpl(component);

        customer = Customer.builder().build();
        customer.setId(CUSTOMER_ID);
        customer.setUsername("BA-00000042");
        customer.setIsDeceased(Boolean.FALSE);
        when(customerRepository.findByIdForRestrictionUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(accountRepository.existsActiveCustomerAccount(ACCOUNT_NUMBER, CUSTOMER_ID)).thenReturn(true);
        when(deceasedStatusRequestRepository.findByCustomerAndStatusInAndDeletedAtIsNull(
         customer, DeceasedStatusRequestStatus.OPEN_STATUSES)).thenReturn(List.of());
        when(mediaServiceClient.getMediaById(10L)).thenReturn(
         MediaUploadResponse.builder().id(10L).url("https://media/10").fileName("evidence.pdf").build());
        when(deceasedStatusRequestRepository.saveAndFlush(any(CustomerDeceasedStatusRequest.class)))
         .thenAnswer(invocation -> (CustomerDeceasedStatusRequest) invocation.getArgument(0));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void submitMarkRequest_persistsPendingRequestWithVerifiedEvidence() {
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, manualRequest());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        CustomerDeceasedStatusRequest saved = capturedSavedRequest();
        assertEquals(DeceasedStatusAction.MARK_DECEASED, saved.getAction());
        assertEquals(DeceasedStatusRequestSource.MANUAL, saved.getSource());
        assertEquals(DeceasedStatusRequestStatus.PENDING, saved.getStatus());
        assertEquals(10L, saved.getFileId());
        assertEquals("https://media/10", saved.getFileUrl());
        assertEquals("Death certificate received", saved.getReason());
        assertEquals(ACCOUNT_NUMBER, saved.getAccountNumber());
        verify(baseServiceComponent).sendMessage(eq("save-audit-trail-event"), any());
        verify(eventPublisher, times(2)).publishEvent(any(SendInAppEvent.class));
    }

    @Test
    void submitMarkRequest_refusesWhenTheAccountNumberDoesNotBelongToTheCustomer() {
        authenticateAs(MAKER);
        CreateDeceasedStatusRequestDto request = CreateDeceasedStatusRequestDto.builder()
         .attachmentFileId(10L).reason("Death certificate received").accountNumber("9999999999999").build();

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void submitMarkRequest_refusesWhenTheAccountNumberBelongsToAnotherCustomer() {
        authenticateAs(MAKER);
        String otherCustomerAccount = "9999999999999";
        when(accountRepository.existsActiveAccountOwnedByAnotherCustomer(otherCustomerAccount, CUSTOMER_ID))
         .thenReturn(true);
        CreateDeceasedStatusRequestDto request = CreateDeceasedStatusRequestDto.builder()
         .attachmentFileId(10L).reason("Death certificate received").accountNumber(otherCustomerAccount).build();

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void submitMarkRequest_allowsSubmissionWithoutAnAccountNumber() {
        authenticateAs(MAKER);
        CreateDeceasedStatusRequestDto request = CreateDeceasedStatusRequestDto.builder()
         .attachmentFileId(10L).reason("Death certificate received").build();

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNull(capturedSavedRequest().getAccountNumber());
        verify(accountRepository, never()).existsActiveCustomerAccount(any(), any());
        verify(accountRepository, never()).existsActiveAccountOwnedByAnotherCustomer(any(), any());
    }

    @Test
    void submitMarkRequest_notifiesMakerAndCheckerAudienceOnAFreshRequest() {
        authenticateAs(MAKER);

        deceasedStatusService.submitMarkRequest(CUSTOMER_ID, manualRequest());

        ArgumentCaptor<SendInAppEvent> eventCaptor = ArgumentCaptor.forClass(SendInAppEvent.class);
        verify(eventPublisher, times(2)).publishEvent(eventCaptor.capture());
        List<SendInAppEvent> events = eventCaptor.getAllValues();
        assertEquals(MAKER, events.get(0).userId());
        assertEquals(PermissionValues.UPDATE_CUSTOMER_CHECKER, events.get(1).userId());
    }

    @Test
    void submitMarkRequest_refusesAnAlreadyDeceasedCustomer() {
        customer.setIsDeceased(Boolean.TRUE);
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, manualRequest());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void submitReversalRequest_persistsPendingRequestForDeceasedCustomer() {
        customer.setIsDeceased(Boolean.TRUE);
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.submitReversalRequest(CUSTOMER_ID, manualRequest());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(DeceasedStatusAction.REVERSE_DECEASED, capturedSavedRequest().getAction());
    }

    @Test
    void submitReversalRequest_refusesACustomerWhoIsNotDeceased() {
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.submitReversalRequest(CUSTOMER_ID, manualRequest());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void submitMarkRequest_refusesANullMediaResponse() {
        when(mediaServiceClient.getMediaById(10L)).thenReturn(null);
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.submitMarkRequest(CUSTOMER_ID, manualRequest());

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void decideRequest_approvesMarkingAndSetsTheCustomerFlag() {
        CustomerDeceasedStatusRequest pending = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        CustomerDeceasedStatusRequest approved = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(approved));
        when(deceasedStatusRequestRepository.updatePendingDecision(
         REQUEST_ID, DeceasedStatusRequestStatus.APPROVED, CHECKER, null,
         DeceasedStatusRequestStatus.PENDING)).thenReturn(1);
        authenticateAs(CHECKER);

        APIResponder<?> response = deceasedStatusService.decideRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(customer.isDeceased());
        verify(customerRepository).save(customer);
        verify(eventPublisher).publishEvent(any(SendInAppEvent.class));
    }

    @Test
    void decideRequest_approvesReversalAndClearsTheCustomerFlag() {
        customer.setIsDeceased(Boolean.TRUE);
        CustomerDeceasedStatusRequest pending = pendingRequest(DeceasedStatusAction.REVERSE_DECEASED);
        CustomerDeceasedStatusRequest approved = decidedRequest(
         DeceasedStatusAction.REVERSE_DECEASED, DeceasedStatusRequestStatus.APPROVED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(approved));
        when(deceasedStatusRequestRepository.updatePendingDecision(
         REQUEST_ID, DeceasedStatusRequestStatus.APPROVED, CHECKER, null,
         DeceasedStatusRequestStatus.PENDING)).thenReturn(1);
        authenticateAs(CHECKER);

        APIResponder<?> response = deceasedStatusService.decideRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(customer.isDeceased());
    }

    @Test
    void decideRequest_rejectsTheSameUserEvenWhenTheyHaveCheckerPermission() {
        CustomerDeceasedStatusRequest pending = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending));
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);

        APIResponder<?> response = deceasedStatusService.decideRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void decideRequest_requiresRemarksWhenRejecting() {
        authenticateAs(CHECKER);

        APIResponder<?> response = deceasedStatusService.decideRequest(
         REQUEST_ID, DeceasedStatusDecisionDto.builder().status(DeceasedStatusRequestStatus.REJECTED).build());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void decideRequest_returnsConflictWhenAnotherCheckerHasAlreadyDecided() {
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(DeceasedStatusAction.MARK_DECEASED)));
        when(deceasedStatusRequestRepository.updatePendingDecision(
         REQUEST_ID, DeceasedStatusRequestStatus.APPROVED, CHECKER, null,
         DeceasedStatusRequestStatus.PENDING)).thenReturn(0);
        authenticateAs(CHECKER);

        APIResponder<?> response = deceasedStatusService.decideRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertFalse(customer.isDeceased());
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void markAutomatically_createsRecordAndMarksTheCustomer_whenNotYetDeceased() {
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.empty());
        authenticateAs("automatic-source");

        APIResponder<?> response = deceasedStatusService.markDeceasedAutomatically(
         CUSTOMER_ID, AutomaticDeceasedStatusRequestDto.builder()
          .attachmentFileId(10L)
          .sourceReference("CLM-2026-001")
          .reason("Death confirmed during claim intimation")
          .build());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(customer.isDeceased());
        CustomerDeceasedStatusRequest saved = capturedSavedRequest();
        assertEquals(DeceasedStatusRequestSource.AUTOMATIC, saved.getSource());
        assertEquals(DeceasedStatusRequestStatus.APPROVED, saved.getStatus());
        assertEquals("CLM-2026-001", saved.getSourceReference());
    }

    @Test
    void markAutomatically_marksTheCustomer_whenNoRequestIsBoundAsOnAKafkaConsumerThread() {
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.empty());
        // The claim settlement arrives on a consumer thread, so there is neither an authenticated
        // user nor a request for the audit trail to stamp.
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();

        APIResponder<?> response = deceasedStatusService.markDeceasedAutomatically(
         CUSTOMER_ID, AutomaticDeceasedStatusRequestDto.builder()
          .attachmentFileId(10L)
          .sourceReference("CLM-2026-001")
          .reason("Death benefit claim CLM-2026-001 was settled and closed")
          .build());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(customer.isDeceased());
        verify(customerRepository).save(customer);
        assertEquals("SYSTEM", capturedSavedRequest().getCreatedBy());
    }

    @Test
    void markFromEvent_marksTheCustomer_whenTheSettledClaimCarriesADeathProof() {
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.empty());
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();

        deceasedStatusService.markDeceasedFromEvent(
         new PolicyClaimEventPayload(CUSTOMER_ID, "CLM-2026-001", 10L));

        assertTrue(customer.isDeceased());
        assertEquals("SYSTEM", capturedSavedRequest().getCreatedBy());
    }

    @Test
    void markFromEvent_marksNobody_whenTheClaimCarriesNoDeathProof() {
        deceasedStatusService.markDeceasedFromEvent(
         new PolicyClaimEventPayload(CUSTOMER_ID, "CLM-2026-002", null));

        assertFalse(customer.isDeceased());
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void markFromEvent_marksNobody_whenThereIsNoPayload() {
        deceasedStatusService.markDeceasedFromEvent(null);

        assertFalse(customer.isDeceased());
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void markAutomatically_supersedesPendingReversalWithoutDuplicating_whenAlreadyDeceased() {
        CustomerDeceasedStatusRequest pendingReversal = pendingRequest(DeceasedStatusAction.REVERSE_DECEASED);
        customer.setIsDeceased(Boolean.TRUE);
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.empty());
        when(deceasedStatusRequestRepository.findByCustomerAndStatusInAndDeletedAtIsNull(
         customer, DeceasedStatusRequestStatus.OPEN_STATUSES)).thenReturn(List.of(pendingReversal));
        when(deceasedStatusRequestRepository.findFirstByCustomerAndActionAndStatusAndDeletedAtIsNullOrderByIdDesc(
         customer, DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED))
         .thenReturn(Optional.of(decidedRequest(DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED)));
        authenticateAs("automatic-source");

        APIResponder<?> response = deceasedStatusService.markDeceasedAutomatically(
         CUSTOMER_ID, AutomaticDeceasedStatusRequestDto.builder()
          .attachmentFileId(10L)
          .sourceReference("CLM-2026-001")
          .reason("Death confirmed during claim intimation")
          .build());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(DeceasedStatusRequestStatus.REJECTED, pendingReversal.getStatus());
        assertTrue(customer.isDeceased());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void markAutomatically_returnsTheExistingRequestForTheSameReference() {
        CustomerDeceasedStatusRequest existing = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED);
        existing.setSource(DeceasedStatusRequestSource.AUTOMATIC);
        existing.setSourceReference("CLM-2026-001");
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.of(existing));
        authenticateAs("automatic-source");

        APIResponder<?> response = deceasedStatusService.markDeceasedAutomatically(
         CUSTOMER_ID, AutomaticDeceasedStatusRequestDto.builder()
          .attachmentFileId(10L)
          .sourceReference("CLM-2026-001")
          .reason("Death confirmed during claim intimation")
          .build());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
        verify(mediaServiceClient, never()).getMediaById(10L);
    }

    @Test
    void markAutomatically_returnsTheRequestCreatedWhileWaitingForTheCustomerLock() {
        CustomerDeceasedStatusRequest existing = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED);
        existing.setSource(DeceasedStatusRequestSource.AUTOMATIC);
        existing.setSourceReference("CLM-2026-001");
        when(deceasedStatusRequestRepository.findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
         CUSTOMER_ID, DeceasedStatusRequestSource.AUTOMATIC, "CLM-2026-001"))
         .thenReturn(Optional.empty())
         .thenReturn(Optional.of(existing));
        authenticateAs("automatic-source");

        APIResponder<?> response = deceasedStatusService.markDeceasedAutomatically(
         CUSTOMER_ID, AutomaticDeceasedStatusRequestDto.builder()
          .attachmentFileId(10L)
          .sourceReference("CLM-2026-001")
          .reason("Death confirmed during claim intimation")
          .build());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).saveAndFlush(any(CustomerDeceasedStatusRequest.class));
    }

    @Test
    void fetchRequest_allowsMakersToReadRequestsWithoutFilteringByCreatedBy() {
        CustomerDeceasedStatusRequest request = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID)).thenReturn(Optional.of(request));
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.fetchRequest(REQUEST_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository).findByIdAndDeletedAtIsNull(REQUEST_ID);
    }

    @Test
    void fetchRequest_includesLatestResubmissionUserAndTime() {
        CustomerDeceasedStatusRequest request = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        CustomerDeceasedStatusRevision latestResubmission = CustomerDeceasedStatusRevision.builder()
         .requestId(REQUEST_ID)
         .status(DeceasedStatusRequestStatus.PENDING)
         .remarks(REVISION_REMARKS)
         .fileId(11L)
         .fileUrl("https://media/11")
         .revisedBy(MAKER)
         .build();
        latestResubmission.setCreatedAt(BusinessTime.nowLocalDateTime());
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID)).thenReturn(Optional.of(request));
        when(deceasedStatusRevisionRepository.findLatestByRequestIdsAndStatus(List.of(REQUEST_ID), DeceasedStatusRequestStatus.PENDING))
         .thenReturn(List.of(latestResubmission));
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.fetchRequest(REQUEST_ID);
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        Map<?, ?> data = (Map<?, ?>) payload.get("data");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MAKER, data.get("resubmittedBy"));
        assertNotNull(data.get("resubmittedAt"));
    }

    @Test
    void fetchRequest_allowsCheckersToReadAnyRequest() {
        CustomerDeceasedStatusRequest request = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID)).thenReturn(Optional.of(request));
        authenticateAs(CHECKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);

        APIResponder<?> response = deceasedStatusService.fetchRequest(REQUEST_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository).findByIdAndDeletedAtIsNull(REQUEST_ID);
    }

    @Test
    void fetchRequest_allowsViewersToReadAnyRequest() {
        CustomerDeceasedStatusRequest request = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID)).thenReturn(Optional.of(request));
        authenticateAs("viewer.one", PermissionValues.VIEW_CUSTOMERS_LIST);

        APIResponder<?> response = deceasedStatusService.fetchRequest(REQUEST_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository).findByIdAndDeletedAtIsNull(REQUEST_ID);
    }

    @Test
    void fetchPendingMarkRequests_allowsMakersToReadAllPendingMarkRequests() {
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_MAKER);
        when(deceasedStatusRequestRepository.findByStatusInAndActionAndDeletedAtIsNull(any(), any(), any())).thenReturn(Page.empty());

        deceasedStatusService.fetchPendingMarkRequests(new MockHttpServletRequest());

        verify(deceasedStatusRequestRepository).findByStatusInAndActionAndDeletedAtIsNull(
         eq(DeceasedStatusRequestStatus.OPEN_STATUSES), eq(DeceasedStatusAction.MARK_DECEASED), any());
    }

    @Test
    void fetchPendingReversalRequests_allowsViewersToReadAllPendingReversalRequests() {
        authenticateAs("viewer.one", PermissionValues.VIEW_CUSTOMERS_LIST);
        when(deceasedStatusRequestRepository.findByStatusInAndActionAndDeletedAtIsNull(any(), any(), any())).thenReturn(Page.empty());

        deceasedStatusService.fetchPendingReversalRequests(new MockHttpServletRequest());

        verify(deceasedStatusRequestRepository).findByStatusInAndActionAndDeletedAtIsNull(
         eq(DeceasedStatusRequestStatus.OPEN_STATUSES), eq(DeceasedStatusAction.REVERSE_DECEASED), any());
    }

    @Test
    void fetchDeceasedCustomers_returnsTheCurrentlyDeceasedCustomers() {
        authenticateAs("viewer.one", PermissionValues.VIEW_CUSTOMERS_LIST);
        when(deceasedStatusRequestRepository.findCurrentlyDeceased(any(), any(), any())).thenReturn(Page.empty());

        deceasedStatusService.fetchDeceasedCustomers(new MockHttpServletRequest());

        verify(deceasedStatusRequestRepository).findCurrentlyDeceased(
         eq(DeceasedStatusAction.MARK_DECEASED), eq(DeceasedStatusRequestStatus.APPROVED), any());
    }

    @Test
    void requestRevision_sendsThePendingRequestBackAndNotifiesTheMaker() {
        CustomerDeceasedStatusRequest pending = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        CustomerDeceasedStatusRequest revised = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.REVISION_REQUESTED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(revised));
        when(deceasedStatusRequestRepository.updatePendingDecision(
         REQUEST_ID, DeceasedStatusRequestStatus.REVISION_REQUESTED, CHECKER, REVISION_REMARKS,
         DeceasedStatusRequestStatus.PENDING)).thenReturn(1);
        authenticateAs(CHECKER);

        ArgumentCaptor<SendInAppEvent> event = ArgumentCaptor.forClass(SendInAppEvent.class);
        APIResponder<?> response = deceasedStatusService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(MAKER, event.getValue().userId());
        ArgumentCaptor<CustomerDeceasedStatusRevision> revisionCaptor = ArgumentCaptor.forClass(CustomerDeceasedStatusRevision.class);
        verify(deceasedStatusRevisionRepository).save(revisionCaptor.capture());
        assertEquals(REVISION_REMARKS, revisionCaptor.getValue().getRemarks());
    }

    @Test
    void requestRevision_rejectsARequestThatIsNotPending() {
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(decidedRequest(DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED)));
        authenticateAs(CHECKER);

        APIResponder<?> response = deceasedStatusService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void requestRevision_rejectsTheSameUserEvenWhenTheyHaveCheckerPermission() {
        CustomerDeceasedStatusRequest pending = pendingRequest(DeceasedStatusAction.MARK_DECEASED);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending));
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);

        APIResponder<?> response = deceasedStatusService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void resubmitAttachment_reopensForReviewAndNotifiesTheReviewingChecker() {
        CustomerDeceasedStatusRequest awaitingRevision = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.REVISION_REQUESTED);
        CustomerDeceasedStatusRequest reopened = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.PENDING);
        CustomerDeceasedStatusRevision latestResubmission = CustomerDeceasedStatusRevision.builder()
         .requestId(REQUEST_ID)
         .status(DeceasedStatusRequestStatus.PENDING)
         .remarks(REVISION_REMARKS)
         .fileId(10L)
         .fileUrl("https://media/10")
         .revisedBy(MAKER)
         .build();
        latestResubmission.setCreatedAt(BusinessTime.nowLocalDateTime());
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(awaitingRevision))
         .thenReturn(Optional.of(reopened));
        when(deceasedStatusRequestRepository.updateResubmittedEvidence(
         REQUEST_ID, DeceasedStatusRequestStatus.PENDING, 10L, "https://media/10",
         DeceasedStatusRequestStatus.REVISION_REQUESTED)).thenReturn(1);
        when(deceasedStatusRevisionRepository.findLatestByRequestIdsAndStatus(List.of(REQUEST_ID), DeceasedStatusRequestStatus.PENDING))
         .thenReturn(List.of(latestResubmission));
        authenticateAs(MAKER);

        ArgumentCaptor<SendInAppEvent> event = ArgumentCaptor.forClass(SendInAppEvent.class);
        APIResponder<?> response = deceasedStatusService.resubmitAttachment(REQUEST_ID, resubmitRequest());
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        Map<?, ?> data = (Map<?, ?>) payload.get("data");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(CHECKER, event.getValue().userId());
        assertEquals(MAKER, data.get("resubmittedBy"));
        assertNotNull(data.get("resubmittedAt"));
        ArgumentCaptor<CustomerDeceasedStatusRevision> revisionCaptor = ArgumentCaptor.forClass(CustomerDeceasedStatusRevision.class);
        verify(deceasedStatusRevisionRepository).save(revisionCaptor.capture());
        assertEquals(REVISION_REMARKS, revisionCaptor.getValue().getRemarks());
    }

    @Test
    void resubmitAttachment_rejectsARequestNotAwaitingRevision() {
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(DeceasedStatusAction.MARK_DECEASED)));
        authenticateAs(MAKER);

        APIResponder<?> response = deceasedStatusService.resubmitAttachment(REQUEST_ID, resubmitRequest());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(deceasedStatusRequestRepository, never()).updateResubmittedEvidence(any(), any(), any(), any(), any());
    }

    @Test
    void resubmitAttachment_allowsAnotherUserWhenTheyHaveMakerPermission() {
        CustomerDeceasedStatusRequest awaitingRevision = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.REVISION_REQUESTED);
        CustomerDeceasedStatusRequest reopened = decidedRequest(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.PENDING);
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(awaitingRevision))
         .thenReturn(Optional.of(reopened));
        when(deceasedStatusRequestRepository.updateResubmittedEvidence(
         REQUEST_ID, DeceasedStatusRequestStatus.PENDING, 10L, "https://media/10",
         DeceasedStatusRequestStatus.REVISION_REQUESTED)).thenReturn(1);
        authenticateAs(CHECKER, PermissionValues.UPDATE_CUSTOMER_MAKER);

        APIResponder<?> response = deceasedStatusService.resubmitAttachment(REQUEST_ID, resubmitRequest());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRequestRepository).updateResubmittedEvidence(
         REQUEST_ID, DeceasedStatusRequestStatus.PENDING, 10L, "https://media/10",
         DeceasedStatusRequestStatus.REVISION_REQUESTED);
    }

    @Test
    void fetchRequestTrail_returnsTheStoredRevisionEntriesForTheRequest() {
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(DeceasedStatusAction.MARK_DECEASED)));
        CustomerDeceasedStatusRevision requestedRevision = CustomerDeceasedStatusRevision.builder()
         .requestId(REQUEST_ID)
         .status(DeceasedStatusRequestStatus.REVISION_REQUESTED)
         .remarks(REVISION_REMARKS)
         .fileId(10L)
         .fileUrl("https://media/10")
         .revisedBy(CHECKER)
         .build();
        CustomerDeceasedStatusRevision reUpload = CustomerDeceasedStatusRevision.builder()
         .requestId(REQUEST_ID)
         .status(DeceasedStatusRequestStatus.PENDING)
         .remarks(REVISION_REMARKS)
         .fileId(11L)
         .fileUrl("https://media/11")
         .revisedBy(MAKER)
         .build();
        when(deceasedStatusRevisionRepository.findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID))
         .thenReturn(List.of(reUpload, requestedRevision));

        APIResponder<?> response = deceasedStatusService.fetchRequestTrail(REQUEST_ID);
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        List<?> data = (List<?>) payload.get("data");
        Map<?, ?> latestTrailEntry = (Map<?, ?>) data.get(0);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(deceasedStatusRevisionRepository).findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID);
        assertEquals(2, data.size());
        assertEquals(11L, ((Number) latestTrailEntry.get("fileId")).longValue());
    }

    @Test
    void fetchRequestTrail_returnsNotFoundWhenTheRequestDoesNotExist() {
        when(deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.empty());

        APIResponder<?> response = deceasedStatusService.fetchRequestTrail(REQUEST_ID);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(deceasedStatusRevisionRepository, never()).findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID);
    }

    private CreateDeceasedStatusRequestDto manualRequest() {
        return CreateDeceasedStatusRequestDto.builder().attachmentFileId(10L).reason("Death certificate received").accountNumber(ACCOUNT_NUMBER).build();
    }

    private DeceasedStatusDecisionDto approval() {
        return DeceasedStatusDecisionDto.builder().status(DeceasedStatusRequestStatus.APPROVED).build();
    }

    private DeceasedStatusRevisionRequestDto revision() {
        return DeceasedStatusRevisionRequestDto.builder().remarks(REVISION_REMARKS).build();
    }

    private ResubmitAttachmentDto resubmitRequest() {
        return ResubmitAttachmentDto.builder().attachmentFileId(10L).build();
    }

    private CustomerDeceasedStatusRequest pendingRequest(DeceasedStatusAction action) {
        CustomerDeceasedStatusRequest request = CustomerDeceasedStatusRequest.builder()
         .customer(customer)
         .action(action)
         .source(DeceasedStatusRequestSource.MANUAL)
         .status(DeceasedStatusRequestStatus.PENDING)
         .fileId(10L)
         .fileUrl("https://media/10")
         .reason("Death certificate received")
         .createdBy(MAKER)
         .build();
        request.setId(REQUEST_ID);
        return request;
    }

    private CustomerDeceasedStatusRequest decidedRequest(
     DeceasedStatusAction action, DeceasedStatusRequestStatus status) {
        CustomerDeceasedStatusRequest request = pendingRequest(action);
        request.setStatus(status);
        request.setReviewedBy(CHECKER);
        if (DeceasedStatusRequestStatus.REVISION_REQUESTED.equals(status)) {
            request.setRemarks(REVISION_REMARKS);
        }
        return request;
    }

    private CustomerDeceasedStatusRequest capturedSavedRequest() {
        ArgumentCaptor<CustomerDeceasedStatusRequest> captor =
         ArgumentCaptor.forClass(CustomerDeceasedStatusRequest.class);
        verify(deceasedStatusRequestRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private void authenticateAs(String username, String... permissions) {
        PrincipalUser principal = PrincipalUser.builder().username(username).build();
        String[] grantedPermissions = permissions.length == 0
         ? new String[]{PermissionValues.UPDATE_CUSTOMER_MAKER}
         : permissions;
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
         principal,
         null,
         stream(grantedPermissions)
          .map(permission -> new SimpleGrantedAuthority("PERMISSION_" + permission))
          .toList()));
    }
}
