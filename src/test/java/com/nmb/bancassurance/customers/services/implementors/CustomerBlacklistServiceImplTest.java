package com.nmb.bancassurance.customers.services.implementors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.components.BlacklistBaseComponent;
import com.nmb.bancassurance.customers.components.BlacklistCustomerDetailsResolver;
import com.nmb.bancassurance.customers.components.CustomerRestrictionResolver;
import com.nmb.bancassurance.customers.components.MediaServiceClient;
import com.nmb.bancassurance.customers.dtos.BlacklistRevisionDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistDecisionDto;
import com.nmb.bancassurance.customers.dtos.request.BlacklistRevisionRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CreateBlacklistRequestDto;
import com.nmb.bancassurance.customers.dtos.request.ResubmitAttachmentDto;
import com.nmb.bancassurance.customers.dtos.response.MediaUploadResponse;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.events.dto.SendInAppEvent;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRevision;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.Organization;
import com.nmb.bancassurance.customers.repository.CustomerBlacklistRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerBlacklistRevisionRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.customers.repository.OrganizationRepository;
import com.nmb.bancassurance.customers.utils.permissions.PermissionValues;
import com.nmb.bancassurance.securitylibrary.dtos.PrincipalUser;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CustomerBlacklistServiceImplTest {
    private static final Long CUSTOMER_ID = 42L;
    private static final Long REQUEST_ID = 7L;
    private static final String MAKER = "maker.one";
    private static final String CHECKER = "checker.two";

    private CustomerBlacklistServiceImpl blacklistService;
    private CustomerRepository customerRepository;
    private CustomerBlacklistRequestRepository blacklistRequestRepository;
    private CustomerBlacklistRevisionRepository blacklistRevisionRepository;
    private GroupRepository groupRepository;
    private OrganizationRepository organizationRepository;
    private BaseServiceComponent baseServiceComponent;
    private MediaServiceClient mediaServiceClient;
    private ApplicationEventPublisher eventPublisher;
    private BlacklistCustomerDetailsResolver customerDetailsResolver;
    private Customer customer;
    private Group group;
    private Organization organisation;

    @BeforeEach
    void setUp() {
        customerRepository = mock(CustomerRepository.class);
        blacklistRequestRepository = mock(CustomerBlacklistRequestRepository.class);
        groupRepository = mock(GroupRepository.class);
        organizationRepository = mock(OrganizationRepository.class);

        BlacklistBaseComponent component = mock(BlacklistBaseComponent.class);
        baseServiceComponent = mock(BaseServiceComponent.class);
        when(component.getBaseServiceComponent()).thenReturn(baseServiceComponent);
        when(component.getCustomerRepository()).thenReturn(customerRepository);
        when(component.getBlacklistRequestRepository()).thenReturn(blacklistRequestRepository);
        blacklistRevisionRepository = mock(CustomerBlacklistRevisionRepository.class);
        when(component.getBlacklistRevisionRepository()).thenReturn(blacklistRevisionRepository);
        when(component.getRestrictionResolver()).thenReturn(new CustomerRestrictionResolver(blacklistRequestRepository, mock(CustomerDeceasedStatusRequestRepository.class)));
        when(component.getGroupRepository()).thenReturn(groupRepository);
        when(component.getOrganizationRepository()).thenReturn(organizationRepository);
        mediaServiceClient = mock(MediaServiceClient.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        customerDetailsResolver = mock(BlacklistCustomerDetailsResolver.class);
        when(component.getMediaServiceClient()).thenReturn(mediaServiceClient);
        when(component.getEventPublisher()).thenReturn(eventPublisher);
        when(component.getCustomerDetailsResolver()).thenReturn(customerDetailsResolver);

        blacklistService = new CustomerBlacklistServiceImpl(component);

        customer = Customer.builder().build();
        customer.setId(CUSTOMER_ID);
        when(customerRepository.findByIdForRestrictionUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        group = Group.builder().name("Savings Group").build();
        group.setId(99L);
        organisation = Organization.builder().name("Acme Ltd").build();
        organisation.setId(77L);
        when(groupRepository.findByIdForRestrictionUpdate(99L)).thenReturn(Optional.of(group));
        when(organizationRepository.findByIdForRestrictionUpdate(77L)).thenReturn(Optional.of(organisation));

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void createBlacklistRequest_persistsPendingRequestForUnrestrictedCustomer() {
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Blacklist request submitted successfully", responseMessage(response));
        CustomerBlacklistRequest saved = capturedSavedRequest();
        assertEquals(BlacklistRequestType.BLACKLIST, saved.getRequestType());
        assertEquals(BlacklistRequestStatus.PENDING, saved.getStatus());
        assertEquals(RestrictionReason.FRAUD, saved.getReason());
    }

    @Test
    void createBlacklistRequest_savesToTheRequestTableOnlyAndNeverToTheTrail() {
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();

        blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        verify(blacklistRequestRepository).saveAndFlush(any(CustomerBlacklistRequest.class));
        verify(blacklistRevisionRepository, never()).save(any());
    }

    @Test
    void createBlacklistRequest_publishesAudit() {
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createBlacklistRequest(
         blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(baseServiceComponent).sendMessage(eq("save-audit-trail-event"), any());
    }

    @Test
    void createBlacklistRequest_isRefused_whenCustomerIsAlreadyBlacklisted() {
        givenLatestRequest(decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED));

        APIResponder<?> response = blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void createBlacklistRequest_isRefused_whenARequestIsAlreadyPending() {
        givenLatestRequest(decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING));

        APIResponder<?> response = blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void createWhitelistRequest_isRefused_whenReasonIsABlacklistReason() {
        givenLatestRequest(decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED));

        APIResponder<?> response = blacklistService.createWhitelistRequest(blacklistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(blacklistRequestRepository, never()).saveAndFlush(any());
    }

    @Test
    void createBlacklistRequest_isRefused_whenReasonIsAWhitelistReason() {
        givenLatestRequest(null);

        APIResponder<?> response = blacklistService.createBlacklistRequest(whitelistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(blacklistRequestRepository, never()).saveAndFlush(any());
    }

    @Test
    void createWhitelistRequest_isRefused_whenCustomerWasNeverBlacklisted() {
        givenLatestRequest(null);

        APIResponder<?> response = blacklistService.createWhitelistRequest(whitelistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void createWhitelistRequest_persistsPendingRequest_whenCustomerIsBlacklisted() {
        givenLatestRequest(decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED));
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createWhitelistRequest(whitelistRequest(BlacklistCustomerType.INDIVIDUAL, CUSTOMER_ID));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Whitelist request submitted successfully", responseMessage(response));
        assertEquals(BlacklistRequestType.WHITELIST, capturedSavedRequest().getRequestType());
        ArgumentCaptor<SendInAppEvent> events = ArgumentCaptor.forClass(SendInAppEvent.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        SendInAppEvent checkerNotification = events.getAllValues().stream()
         .filter(event -> PermissionValues.UPDATE_CUSTOMER_CHECKER.equals(event.userId()))
         .findFirst().orElseThrow();
        assertEquals("Whitelist Request", checkerNotification.title());
        assertEquals("A whitelist request awaits your review", checkerNotification.message());
    }

    @Test
    void createBlacklistRequest_persistsPendingRequestForForeigner() {
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.FOREIGNER, CUSTOMER_ID));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(CUSTOMER_ID, capturedSavedRequest().getCustomerId());
        assertEquals(BlacklistCustomerType.FOREIGNER, capturedSavedRequest().getCustomerType());
    }

    @Test
    void createBlacklistRequest_supportsNonIndividualCustomers() {
        customer.setClientType(ClientType.NON_INDIVIDUAL);
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createBlacklistRequest(
         blacklistRequest(BlacklistCustomerType.NON_INDIVIDUAL, CUSTOMER_ID)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
         BlacklistCustomerType.NON_INDIVIDUAL,
         capturedSavedRequest().getCustomerType()
        );
    }

    @Test
    void createBlacklistRequest_persistsPendingRequestForGroupWithoutDuplicatingServiceLogic() {
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(group.getId()), any()))
         .thenReturn(Optional.empty());
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createBlacklistRequest(blacklistRequest(BlacklistCustomerType.GROUP, 99L));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(99L, capturedSavedRequest().getCustomerId());
        assertEquals(BlacklistCustomerType.GROUP, capturedSavedRequest().getCustomerType());
    }

    @Test
    void createWhitelistRequest_persistsPendingRequestForOrganisationWithoutDuplicatingServiceLogic() {
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(organisation.getId()), any()))
         .thenReturn(Optional.of(decidedOrganisationRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED)));
        whenSaveAndFlushEchoesTheRequest();

        APIResponder<?> response = blacklistService.createWhitelistRequest(whitelistRequest(BlacklistCustomerType.ORGANIZATION, 77L));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(77L, capturedSavedRequest().getCustomerId());
        assertEquals(BlacklistCustomerType.ORGANIZATION, capturedSavedRequest().getCustomerType());
    }

    @Test
    void decideBlacklistRequest_approvesPendingRequestAndRecordsTheChecker() {
        CustomerBlacklistRequest pending = pendingRequest(BlacklistRequestType.BLACKLIST);
        CustomerBlacklistRequest approved = decidedRequest(
         BlacklistRequestType.BLACKLIST,
         BlacklistRequestStatus.APPROVED
        );
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(approved));
        when(blacklistRequestRepository.updatePendingDecision(
         REQUEST_ID,
         BlacklistRequestStatus.APPROVED,
         CHECKER,
         null,
         BlacklistRequestStatus.PENDING
        )).thenReturn(1);
        authenticateAs(CHECKER);

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(approved.resultingRestriction().isPresent());
        verify(blacklistRequestRepository).updatePendingDecision(
         REQUEST_ID,
         BlacklistRequestStatus.APPROVED,
         CHECKER,
         null,
         BlacklistRequestStatus.PENDING
        );
    }

    @Test
    void decideBlacklistRequest_isRefused_whenRejectionCarriesNoRemarks() {
        BlacklistDecisionDto rejectionWithoutRemarks = BlacklistDecisionDto.builder()
         .status(BlacklistRequestStatus.REJECTED)
         .build();

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, rejectionWithoutRemarks);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void decideBlacklistRequest_isRefused_whenTheDecisionDoesNotResolveTheRequest() {
        BlacklistDecisionDto notADecision = BlacklistDecisionDto.builder()
         .status(BlacklistRequestStatus.PENDING)
         .build();

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, notADecision);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void decideBlacklistRequest_isRefused_whenTheRequestWasAlreadyDecided() {
        CustomerBlacklistRequest decided = decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(decided));
        authenticateAs(CHECKER);

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never())
         .updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void decideBlacklistRequest_returnsNotFound_whenRequestIsMissing() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.empty());
        authenticateAs(CHECKER);

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void rejectingABlacklistRequest_leavesTheCustomerUnrestricted() {
        CustomerBlacklistRequest pending = pendingRequest(BlacklistRequestType.BLACKLIST);
        CustomerBlacklistRequest rejected = decidedRequest(
         BlacklistRequestType.BLACKLIST,
         BlacklistRequestStatus.REJECTED
        );
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(rejected));
        when(blacklistRequestRepository.updatePendingDecision(any(), any(), any(), any(), any()))
         .thenReturn(1);
        authenticateAs(CHECKER);

        blacklistService.decideBlacklistRequest(REQUEST_ID, rejection());

        assertTrue(rejected.resultingRestriction().isEmpty());
    }

    @Test
    void rejectingAWhitelistRequest_keepsTheCustomerBlacklisted() {
        CustomerBlacklistRequest pending = pendingRequest(BlacklistRequestType.WHITELIST);
        CustomerBlacklistRequest rejected = decidedRequest(
         BlacklistRequestType.WHITELIST,
         BlacklistRequestStatus.REJECTED
        );
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending))
         .thenReturn(Optional.of(rejected));
        when(blacklistRequestRepository.updatePendingDecision(any(), any(), any(), any(), any()))
         .thenReturn(1);
        authenticateAs(CHECKER);

        blacklistService.decideBlacklistRequest(REQUEST_ID, rejection());

        assertFalse(rejected.resultingRestriction().isEmpty());
    }

    @Test
    void decideBlacklistRequest_returnsConflict_whenAnotherCheckerWinsTheDecisionRace() {
        CustomerBlacklistRequest pending = pendingRequest(BlacklistRequestType.BLACKLIST);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending));
        when(blacklistRequestRepository.updatePendingDecision(
         REQUEST_ID,
         BlacklistRequestStatus.APPROVED,
         CHECKER,
         null,
         BlacklistRequestStatus.PENDING
        )).thenReturn(0);
        authenticateAs(CHECKER);

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).save(any());
    }

    @Test
    void decideBlacklistRequest_rejectsTheSameUserEvenWhenTheyHaveCheckerPermission() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(BlacklistRequestType.BLACKLIST)));
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);

        APIResponder<?> response = blacklistService.decideBlacklistRequest(REQUEST_ID, approval());

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(blacklistRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void requestRevision_sendsThePendingRequestBackAndNotifiesTheMaker() {
        CustomerBlacklistRequest pending = pendingRequest(BlacklistRequestType.BLACKLIST);
        CustomerBlacklistRequest revised = decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REVISION_REQUESTED);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pending)).thenReturn(Optional.of(revised));
        when(blacklistRequestRepository.updatePendingDecision(
         REQUEST_ID, BlacklistRequestStatus.REVISION_REQUESTED, CHECKER, "Attach a clearer document", BlacklistRequestStatus.PENDING)).thenReturn(1);
        authenticateAs(CHECKER);

        ArgumentCaptor<SendInAppEvent> event = ArgumentCaptor.forClass(SendInAppEvent.class);
        APIResponder<?> response = blacklistService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(MAKER, event.getValue().userId());
        verify(blacklistRevisionRepository).save(any(CustomerBlacklistRevision.class));
    }

    @Test
    void requestRevision_isRefused_whenTheRequestIsNotPending() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED)));
        authenticateAs(CHECKER);

        APIResponder<?> response = blacklistService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void requestRevision_rejectsTheSameUserEvenWhenTheyHaveCheckerPermission() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(BlacklistRequestType.BLACKLIST)));
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);

        APIResponder<?> response = blacklistService.requestRevision(REQUEST_ID, revision());

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(blacklistRequestRepository, never()).updatePendingDecision(any(), any(), any(), any(), any());
    }

    @Test
    void resubmitAttachment_reopensForReviewAndNotifiesTheReviewingChecker() {
        CustomerBlacklistRequest awaiting = decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REVISION_REQUESTED);
        awaiting.setRemarks("Attach a clearer document");
        CustomerBlacklistRequest reopened = decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);
        CustomerBlacklistRevision latestResubmission = CustomerBlacklistRevision.builder()
         .requestId(REQUEST_ID)
         .status(BlacklistRequestStatus.PENDING)
         .remarks("Attach a clearer document")
         .fileId(20L)
         .fileUrl("https://media/20")
         .revisedBy(MAKER)
         .build();
        latestResubmission.setCreatedAt(LocalDateTime.now());
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(awaiting)).thenReturn(Optional.of(reopened));
        when(mediaServiceClient.getMediaById(20L)).thenReturn(
         MediaUploadResponse.builder().id(20L).url("https://media/20").fileName("clear.pdf").build());
        when(blacklistRequestRepository.updateResubmittedEvidence(
         REQUEST_ID, BlacklistRequestStatus.PENDING, 20L, "https://media/20", BlacklistRequestStatus.REVISION_REQUESTED)).thenReturn(1);
        when(blacklistRevisionRepository.findLatestByRequestIdsAndStatus(List.of(REQUEST_ID), BlacklistRequestStatus.PENDING))
         .thenReturn(List.of(latestResubmission));
        authenticateAs(MAKER);

        ArgumentCaptor<SendInAppEvent> event = ArgumentCaptor.forClass(SendInAppEvent.class);
        APIResponder<?> response = blacklistService.resubmitAttachment(REQUEST_ID, resubmitRequest());
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        Map<?, ?> data = (Map<?, ?>) payload.get("data");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(CHECKER, event.getValue().userId());
        assertEquals(MAKER, data.get("resubmittedBy"));
        assertNotNull(data.get("resubmittedAt"));
        verify(blacklistRequestRepository).updateResubmittedEvidence(
         REQUEST_ID, BlacklistRequestStatus.PENDING, 20L, "https://media/20", BlacklistRequestStatus.REVISION_REQUESTED);
        ArgumentCaptor<CustomerBlacklistRevision> revisionCaptor = ArgumentCaptor.forClass(CustomerBlacklistRevision.class);
        verify(blacklistRevisionRepository).save(revisionCaptor.capture());
        assertEquals("Attach a clearer document", revisionCaptor.getValue().getRemarks());
    }

    @Test
    void resubmitAttachment_isRefused_whenRevisionRequestHasNoRemarks() {
        CustomerBlacklistRequest awaiting = decidedRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REVISION_REQUESTED);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(awaiting));
        authenticateAs(MAKER);

        APIResponder<?> response = blacklistService.resubmitAttachment(REQUEST_ID, resubmitRequest());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).updateResubmittedEvidence(any(), any(), any(), any(), any());
        verify(blacklistRevisionRepository, never()).save(any(CustomerBlacklistRevision.class));
    }

    @Test
    void resubmitAttachment_isRefused_whenTheRequestIsNotAwaitingRevision() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(BlacklistRequestType.BLACKLIST)));
        authenticateAs(MAKER);

        APIResponder<?> response = blacklistService.resubmitAttachment(REQUEST_ID, resubmitRequest());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verify(blacklistRequestRepository, never()).updateResubmittedEvidence(any(), any(), any(), any(), any());
    }

    // The endpoint decides the request type; query parameters are not used to filter the list.
    @Test
    void fetchWhitelistRequests_returnsEveryRequestOfThatTypeForAChecker() {
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);
        when(blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(any(), any()))
         .thenReturn(Page.empty());

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setParameter("status", "approved");
        servletRequest.setParameter("type", "FOREIGNER");

        blacklistService.fetchWhitelistRequests(servletRequest);

        verify(blacklistRequestRepository).findByRequestTypeAndDeletedAtIsNull(
         eq(BlacklistRequestType.WHITELIST), any());
    }

    @Test
    void fetchBlacklistRequests_returnsEveryRequestOfThatTypeForAnyAuthorisedUser() {
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_MAKER);
        when(blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(any(), any()))
         .thenReturn(Page.empty());

        blacklistService.fetchBlacklistRequests(new MockHttpServletRequest());

        verify(blacklistRequestRepository).findByRequestTypeAndDeletedAtIsNull(
         eq(BlacklistRequestType.BLACKLIST), any());
    }

    @Test
    void fetchBlacklistedCustomers_queriesTheBlacklistedRestrictionAndIgnoresQueryParams() {
        when(blacklistRequestRepository.findCurrentlyBlacklisted(any(), any(), any(), any(), any()))
         .thenReturn(Page.empty());

        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setParameter("type", "ORGANIZATION");
        servletRequest.setParameter("status", "PENDING_WHITELIST");

        blacklistService.fetchBlacklistedCustomers(servletRequest);

        verify(blacklistRequestRepository).findCurrentlyBlacklisted(
         eq(BlacklistRequestType.BLACKLIST), eq(BlacklistRequestType.WHITELIST),
         eq(BlacklistRequestStatus.APPROVED), eq(BlacklistRequestStatus.REJECTED), any());
    }

    @Test
    void fetchRequest_returnsNotFoundWhenTheRequestDoesNotExist() {
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_MAKER);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.empty());

        APIResponder<?> response = blacklistService.fetchRequest(REQUEST_ID);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void fetchRequest_allowsAnyAuthorisedUserToFetchAnyRequest() {
        CustomerBlacklistRequest request = pendingRequest(BlacklistRequestType.BLACKLIST);
        authenticateAs(CHECKER, PermissionValues.UPDATE_CUSTOMER_CHECKER);
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(request));

        APIResponder<?> response = blacklistService.fetchRequest(REQUEST_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(blacklistRequestRepository).findByIdAndDeletedAtIsNull(REQUEST_ID);
    }

    @Test
    void fetchPendingWhitelistCustomers_queriesThePendingWhitelistRestriction() {
        when(blacklistRequestRepository.findLatestPendingByRequestType(any(), any(), any()))
         .thenReturn(Page.empty());

        blacklistService.fetchPendingWhitelistCustomers(new MockHttpServletRequest());

        verify(blacklistRequestRepository).findLatestPendingByRequestType(
         eq(BlacklistRequestType.WHITELIST), eq(BlacklistRequestStatus.PENDING), any());
    }

    @Test
    void createBlacklistRequest_resolvesTheAttachmentAndNotifiesTheMakerAndCheckerAudience() {
        givenLatestRequest(null);
        whenSaveAndFlushEchoesTheRequest();
        when(mediaServiceClient.getMediaById(10L)).thenReturn(
         MediaUploadResponse.builder().id(10L).url("https://media/10").fileName("evidence.pdf").build());
        authenticateAs(MAKER, PermissionValues.UPDATE_CUSTOMER_MAKER);

        CreateBlacklistRequestDto request = CreateBlacklistRequestDto.builder()
         .customerType(BlacklistCustomerType.INDIVIDUAL).customerId(CUSTOMER_ID)
         .reason(RestrictionReason.FRAUD).attachmentFileId(10L).build();

        APIResponder<?> response = blacklistService.createBlacklistRequest(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        CustomerBlacklistRequest saved = capturedSavedRequest();
        assertEquals(10L, saved.getFileId());
        assertEquals("https://media/10", saved.getFileUrl());
        verify(mediaServiceClient).getMediaById(10L);

        ArgumentCaptor<SendInAppEvent> events = ArgumentCaptor.forClass(SendInAppEvent.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        assertTrue(events.getAllValues().stream().anyMatch(event -> MAKER.equals(event.userId())));
        SendInAppEvent checkerNotification = events.getAllValues().stream()
         .filter(event -> PermissionValues.UPDATE_CUSTOMER_CHECKER.equals(event.userId()))
         .findFirst().orElseThrow();
        assertEquals("Blacklist Request", checkerNotification.title());
        assertEquals("A blacklist request awaits your review", checkerNotification.message());
        assertEquals("CHECKER", checkerNotification.metadata().get("audience"));
    }

    @Test
    void fetchRequestTrail_returnsTheStoredRevisionsLatestFirst() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.of(pendingRequest(BlacklistRequestType.BLACKLIST)));
        CustomerBlacklistRevision requestedRevision = trailEntry(BlacklistRequestStatus.REVISION_REQUESTED, "Attach a clearer document", 10L);
        CustomerBlacklistRevision reUpload = trailEntry(BlacklistRequestStatus.PENDING, "Attach a clearer document", 11L);
        when(blacklistRevisionRepository.findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID))
         .thenReturn(List.of(reUpload, requestedRevision));

        APIResponder<List<BlacklistRevisionDto>> response = blacklistService.fetchRequestTrail(REQUEST_ID);
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        List<?> data = (List<?>) payload.get("data");
        Map<?, ?> latestTrailEntry = (Map<?, ?>) data.get(0);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(blacklistRevisionRepository).findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID);
        assertNotNull(response.getBody());
        assertEquals(2, data.size());
        assertEquals(11L, ((Number) latestTrailEntry.get("fileId")).longValue());
    }

    @Test
    void fetchRequestTrail_returnsNotFoundWhenTheRequestDoesNotExist() {
        when(blacklistRequestRepository.findByIdAndDeletedAtIsNull(REQUEST_ID))
         .thenReturn(Optional.empty());

        APIResponder<List<BlacklistRevisionDto>> response = blacklistService.fetchRequestTrail(REQUEST_ID);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(blacklistRevisionRepository, never()).findByRequestIdAndDeletedAtIsNullOrderByIdDesc(REQUEST_ID);
    }

    private CustomerBlacklistRevision trailEntry(BlacklistRequestStatus status, String remarks, Long fileId) {
        return CustomerBlacklistRevision.builder()
         .requestId(REQUEST_ID).status(status).remarks(remarks).fileId(fileId).fileUrl("https://media/" + fileId).revisedBy(CHECKER).build();
    }

    private void givenLatestRequest(CustomerBlacklistRequest latest) {
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(CUSTOMER_ID), any()))
         .thenReturn(Optional.ofNullable(latest));
    }

    private void whenSaveAndFlushEchoesTheRequest() {
        when(blacklistRequestRepository.saveAndFlush(any(CustomerBlacklistRequest.class)))
         .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CustomerBlacklistRequest capturedSavedRequest() {
        ArgumentCaptor<CustomerBlacklistRequest> captor = ArgumentCaptor.forClass(CustomerBlacklistRequest.class);
        verify(blacklistRequestRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private String responseMessage(APIResponder<?> response) {
        Map<?, ?> payload = new ObjectMapper().convertValue(response.getBody(), Map.class);
        return (String) payload.get("message");
    }

    private CustomerBlacklistRequest pendingRequest(BlacklistRequestType type) {
        return CustomerBlacklistRequest.builder()
         .id(REQUEST_ID)
         .customerId(CUSTOMER_ID)
         .customerType(BlacklistCustomerType.INDIVIDUAL)
         .requestType(type)
         .status(BlacklistRequestStatus.PENDING)
         .reason(RestrictionReason.FRAUD)
         .createdBy(MAKER)
         .build();
    }

    private CustomerBlacklistRequest decidedRequest(BlacklistRequestType type, BlacklistRequestStatus status) {
        return CustomerBlacklistRequest.builder()
         .id(REQUEST_ID)
         .customerId(CUSTOMER_ID)
         .customerType(BlacklistCustomerType.INDIVIDUAL)
         .requestType(type)
         .status(status)
         .reason(RestrictionReason.FRAUD)
         .createdBy(MAKER)
         .reviewedBy(CHECKER)
         .build();
    }

    private CustomerBlacklistRequest decidedOrganisationRequest(BlacklistRequestType type, BlacklistRequestStatus status) {
        return CustomerBlacklistRequest.builder()
         .id(REQUEST_ID)
         .customerId(organisation.getId())
         .customerType(BlacklistCustomerType.ORGANIZATION)
         .requestType(type)
         .status(status)
         .reason(RestrictionReason.FRAUD)
         .createdBy(MAKER)
         .reviewedBy(CHECKER)
         .build();
    }

    private CreateBlacklistRequestDto blacklistRequest(BlacklistCustomerType customerType, Long customerId) {
        return CreateBlacklistRequestDto.builder()
         .customerType(customerType).customerId(customerId).reason(RestrictionReason.FRAUD).build();
    }

    private CreateBlacklistRequestDto whitelistRequest(BlacklistCustomerType customerType, Long customerId) {
        return CreateBlacklistRequestDto.builder()
         .customerType(customerType).customerId(customerId).reason(RestrictionReason.REVIEW_COMPLETED).build();
    }

    private BlacklistDecisionDto approval() {
        return BlacklistDecisionDto.builder().status(BlacklistRequestStatus.APPROVED).build();
    }

    private BlacklistDecisionDto rejection() {
        return BlacklistDecisionDto.builder()
         .status(BlacklistRequestStatus.REJECTED)
         .remarks("Insufficient evidence")
         .build();
    }

    private BlacklistRevisionRequestDto revision() {
        return BlacklistRevisionRequestDto.builder().remarks("Attach a clearer document").build();
    }

    private ResubmitAttachmentDto resubmitRequest() {
        return ResubmitAttachmentDto.builder().attachmentFileId(20L).build();
    }

    private void authenticateAs(String username, String... permissions) {
        PrincipalUser principal = PrincipalUser.builder().username(username).build();
        SecurityContextHolder.getContext().setAuthentication(
         new UsernamePasswordAuthenticationToken(
          principal,
          null,
          permissions == null
           ? List.of()
           : java.util.Arrays.stream(permissions)
           .map(permission -> new SimpleGrantedAuthority("PERMISSION_" + permission))
           .toList()));
    }
}
