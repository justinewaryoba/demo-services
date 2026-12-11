package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationListItemDto;
import com.nmb.bancassurance.customers.enumeration.RestrictionReason;
import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestType;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.enumeration.GroupStatus;
import com.nmb.bancassurance.customers.enumeration.OrganizationStatus;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.Organization;
import com.nmb.bancassurance.customers.components.BlacklistCustomerDetailsResolver.BlacklistCustomerDetails;
import com.nmb.bancassurance.customers.repository.CustomerBlacklistRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.customers.repository.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerRestrictionResolverTest {

    private CustomerRestrictionResolver resolver;
    private CustomerBlacklistRequestRepository blacklistRequestRepository;
    private CustomerDeceasedStatusRequestRepository deceasedRequestRepository;
    private Customer customer;

    @BeforeEach
    void setUp() {
        blacklistRequestRepository = mock(CustomerBlacklistRequestRepository.class);
        deceasedRequestRepository = mock(CustomerDeceasedStatusRequestRepository.class);
        resolver = new CustomerRestrictionResolver(blacklistRequestRepository, deceasedRequestRepository);
        customer = Customer.builder().build();
        customer.setId(42L);
    }

    @Test
    void customerWithNoRequestHistory_isEligible() {
        givenLatestRequest(null);

        assertTrue(resolver.isEligibleForCover(customer));
        assertTrue(resolver.restrictionOf(customer).isEmpty());
    }

    @Test
    void deceasedCustomer_isNotEligibleForCover_evenWithoutARestriction() {
        customer.setIsDeceased(Boolean.TRUE);
        givenLatestRequest(null);

        assertFalse(resolver.isEligibleForCover(customer));
    }

    @Test
    void deceasedCustomer_isNotEligibleForCover_inTheBatchMemberCheck() {
        customer.setIsDeceased(Boolean.TRUE);

        assertFalse(resolver.isEligibleForCover(Map.of(), customer));
    }

    @Test
    void pendingDeceasedMark_blocksCover() {
        customer.setStatus(CustomerStatus.ACTIVE);
        givenLatestRequest(null);
        when(deceasedRequestRepository.existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(
         customer.getId(), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES)).thenReturn(true);

        assertFalse(resolver.isEligibleForCover(customer));
    }

    @Test
    void pendingDeceasedMark_blocksCover_inTheBatchMemberCheck() {
        assertFalse(resolver.isEligibleForCover(
         Map.of(customer.getId(), CustomerStatus.PENDING_DECEASED), customer));
    }

    @Test
    void pendingBlacklistRequest_blocksCover() {
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        assertFalse(resolver.isEligibleForCover(customer));
        assertEquals(Optional.of(CustomerStatus.PENDING_BLACKLIST), resolver.restrictionOf(customer));
    }

    @Test
    void approvedBlacklistRequest_blocksCover() {
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);

        assertFalse(resolver.isEligibleForCover(customer));
        assertEquals(Optional.of(CustomerStatus.BLACKLISTED), resolver.restrictionOf(customer));
    }

    @Test
    void rejectedBlacklistRequest_leavesCustomerEligible() {
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REJECTED);

        assertTrue(resolver.isEligibleForCover(customer));
    }

    // A rejected blacklist restores the customer's normal status: ACTIVE for a complete profile.
    @Test
    void rejectedBlacklistRequest_revertsListStatusToActiveForCompleteProfile() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.TRUE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REJECTED);

        assertEquals(CustomerStatus.ACTIVE, listStatusOfCustomer());
    }

    // ...and PENDING for an incomplete profile.
    @Test
    void rejectedBlacklistRequest_revertsListStatusToPendingForIncompleteProfile() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.FALSE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.REJECTED);

        assertEquals(CustomerStatus.PENDING, listStatusOfCustomer());
    }

    // A rejected whitelist leaves the customer BLACKLISTED.
    @Test
    void rejectedWhitelistRequest_keepsListStatusBlacklisted() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.TRUE);
        givenLatestRequest(BlacklistRequestType.WHITELIST, BlacklistRequestStatus.REJECTED);

        assertEquals(CustomerStatus.BLACKLISTED, listStatusOfCustomer());
    }

    @Test
    void pendingWhitelistRequest_stillBlocksCover() {
        givenLatestRequest(BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        assertFalse(resolver.isEligibleForCover(customer));
        assertEquals(Optional.of(CustomerStatus.PENDING_WHITELIST), resolver.restrictionOf(customer));
    }

    @Test
    void approvedWhitelistRequest_restoresEligibility() {
        givenLatestRequest(BlacklistRequestType.WHITELIST, BlacklistRequestStatus.APPROVED);

        assertTrue(resolver.isEligibleForCover(customer));
    }

    @Test
    void rejectedWhitelistRequest_keepsCustomerBlocked() {
        givenLatestRequest(BlacklistRequestType.WHITELIST, BlacklistRequestStatus.REJECTED);

        assertFalse(resolver.isEligibleForCover(customer));
        assertEquals(Optional.of(CustomerStatus.BLACKLISTED), resolver.restrictionOf(customer));
    }

    @Test
    void blacklistedGroup_isBlockedIndependentlyOfItsMembers() {
        Group group = new Group();
        group.setId(7L);
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(group.getId()), any()))
                .thenReturn(Optional.of(CustomerBlacklistRequest.builder()
                        .customerId(group.getId())
                        .customerType(BlacklistCustomerType.GROUP)
                        .requestType(BlacklistRequestType.BLACKLIST)
                        .status(BlacklistRequestStatus.APPROVED)
                        .reason(RestrictionReason.FRAUD)
                        .createdBy("maker.one")
                        .build()));

        assertFalse(resolver.restrictionOf(group).isEmpty());
        assertEquals(Optional.of(CustomerStatus.BLACKLISTED), resolver.restrictionOf(group));
    }

    @Test
    void blacklistedOrganisation_isBlocked() {
        Organization organisation = new Organization();
        organisation.setId(9L);
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(organisation.getId()), any()))
                .thenReturn(Optional.of(CustomerBlacklistRequest.builder()
                        .customerId(organisation.getId())
                        .customerType(BlacklistCustomerType.ORGANIZATION)
                        .requestType(BlacklistRequestType.BLACKLIST)
                        .status(BlacklistRequestStatus.PENDING)
                        .reason(RestrictionReason.FRAUD)
                        .createdBy("maker.one")
                        .build()));

        assertFalse(resolver.restrictionOf(organisation).isEmpty());
        assertEquals(Optional.of(CustomerStatus.PENDING_BLACKLIST), resolver.restrictionOf(organisation));
    }

    @Test
    void groupWithNoRequestHistory_isEligible() {
        Group group = new Group();
        group.setId(8L);
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(group.getId()), any()))
                .thenReturn(Optional.empty());

        assertTrue(resolver.restrictionOf(group).isEmpty());
    }

    @Test
    void foreignerAndIncompleteKycCustomers_areResolvedLikeAnyOtherCustomer() {
        customer.setIsForeigner(Boolean.TRUE);
        customer.setHasCompleteKyc(Boolean.FALSE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);

        assertFalse(resolver.isEligibleForCover(customer));
    }

    @Test
    void batchListStatus_returnsPendingForIncompleteActiveCustomer() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.FALSE);
        givenLatestRequest(null);

        assertEquals(CustomerStatus.PENDING, listStatusOfCustomer());
    }

    @Test
    void batchListStatus_returnsBlacklistedWhenRestrictionOutranksLifecycleStatus() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.TRUE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);

        assertEquals(CustomerStatus.BLACKLISTED, listStatusOfCustomer());
    }

    @Test
    void batchListStatus_returnsBlacklistRequestedWhenPendingBlacklistOutranksPendingProfileStatus() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.FALSE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        assertEquals(CustomerStatus.PENDING_BLACKLIST, listStatusOfCustomer());
    }

    @Test
    void batchListStatus_returnsWhitelistRequestedWhenPendingWhitelistExists() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.TRUE);
        givenLatestRequest(BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        assertEquals(CustomerStatus.PENDING_WHITELIST, listStatusOfCustomer());
    }

    @Test
    void batchListStatus_returnsActiveForNonIndividual() {
        customer.setClientType(ClientType.NON_INDIVIDUAL);
        customer.setStatus(null);
        customer.setHasCompleteKyc(Boolean.TRUE);
        givenLatestRequest(null);

        assertEquals(CustomerStatus.ACTIVE, listStatusOfCustomer());
    }

    // The member badge never applied the non-individual rule; it reports the stored status.
    @Test
    void customerStatusNameOf_reportsTheStoredStatusForNonIndividual() {
        customer.setClientType(ClientType.NON_INDIVIDUAL);
        customer.setStatus(CustomerStatus.SUSPENDED);
        givenLatestRequest(null);

        assertEquals(CustomerStatus.SUSPENDED.name(), resolver.customerStatusNameOf(customer));
    }

    @Test
    void customerStatusNameOf_reportsDeceased_whenCustomerIsDeceased() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setIsDeceased(Boolean.TRUE);
        givenLatestRequest(null);

        assertEquals(CustomerStatus.DECEASED.name(), resolver.customerStatusNameOf(customer));
    }

    @Test
    void deceasedStatus_overridesABlacklistRestriction() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setIsDeceased(Boolean.TRUE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        assertEquals(CustomerStatus.DECEASED.name(), resolver.customerStatusNameOf(customer));
    }

    @Test
    void customerStatusNameOf_reportsPendingDeceased_whenAMarkRequestIsPending() {
        customer.setStatus(CustomerStatus.ACTIVE);
        givenLatestRequest(null);
        when(deceasedRequestRepository.existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(
         customer.getId(), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES)).thenReturn(true);

        assertEquals(CustomerStatus.PENDING_DECEASED.name(), resolver.customerStatusNameOf(customer));
    }

    @Test
    void blacklistRestriction_takesPrecedenceOverPendingDeceased() {
        customer.setStatus(CustomerStatus.ACTIVE);
        givenLatestRequest(BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);
        when(deceasedRequestRepository.existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(
         customer.getId(), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES)).thenReturn(true);

        assertEquals(CustomerStatus.PENDING_BLACKLIST.name(), resolver.customerStatusNameOf(customer));
    }

    private void givenLatestRequest(BlacklistRequestType type, BlacklistRequestStatus status) {
        givenLatestRequest(CustomerBlacklistRequest.builder()
                .customerId(customer.getId())
                .customerType(BlacklistCustomerType.INDIVIDUAL)
                .requestType(type)
                .status(status)
                .reason(RestrictionReason.FRAUD)
                .createdBy("maker.one")
                .build());
    }

    private void givenLatestRequest(CustomerBlacklistRequest latest) {
        when(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(eq(customer.getId()), any()))
                .thenReturn(Optional.ofNullable(latest));
        when(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(eq(List.of(customer.getId())), any()))
                .thenReturn(latest == null ? List.of() : List.of(latest));
    }

    private CustomerStatus listStatusOfCustomer() {
        return resolver.customerListStatusesByCustomerId(List.of(customer)).get(customer.getId());
    }

    @Test
    void nonActiveStatuses_passThroughUnchangedRegardlessOfKyc() {
        givenLatestRequest(null);
        for (CustomerStatus stored : new CustomerStatus[]{CustomerStatus.SUSPENDED, CustomerStatus.INACTIVE, CustomerStatus.DELETED}) {
            customer.setStatus(stored);
            customer.setHasCompleteKyc(Boolean.FALSE);
            assertEquals(stored, listStatusOfCustomer());
        }
    }

    // customers.status is nullable, and Collectors.toMap rejects null values. A page containing
    // a customer with no stored status must still render rather than fail.
    @Test
    void batchStatuses_tolerateACustomerWithNoStoredStatus() {
        customer.setStatus(null);
        when(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(eq(List.of(42L)), any())).thenReturn(List.of());

        Map<Long, CustomerStatus> listStatuses = resolver.customerListStatusesByCustomerId(List.of(customer));
        Map<Long, CustomerStatus> memberStatuses = resolver.customerMemberStatusesByCustomerId(List.of(customer));

        assertTrue(listStatuses.containsKey(42L));
        assertNull(listStatuses.get(42L));
        assertTrue(memberStatuses.containsKey(42L));
        assertNull(memberStatuses.get(42L));
    }

    @Test
    void batchListStatuses_applyTheRestrictionAheadOfTheStoredStatus() {
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setHasCompleteKyc(Boolean.TRUE);
        when(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(eq(List.of(42L)), any()))
                .thenReturn(List.of(CustomerBlacklistRequest.builder()
                        .customerId(customer.getId())
                        .customerType(BlacklistCustomerType.INDIVIDUAL)
                        .requestType(BlacklistRequestType.BLACKLIST)
                        .status(BlacklistRequestStatus.APPROVED)
                        .reason(RestrictionReason.FRAUD)
                        .createdBy("maker.one")
                        .build()));

        assertEquals(CustomerStatus.BLACKLISTED,
                resolver.customerListStatusesByCustomerId(List.of(customer)).get(42L));
    }

    // The member rule reports the stored status; unlike the list rule it has no non-individual override.
    @Test
    void batchMemberStatuses_doNotApplyTheNonIndividualOverride() {
        customer.setClientType(ClientType.NON_INDIVIDUAL);
        customer.setStatus(CustomerStatus.SUSPENDED);
        when(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(eq(List.of(42L)), any())).thenReturn(List.of());

        assertEquals(CustomerStatus.SUSPENDED,
                resolver.customerMemberStatusesByCustomerId(List.of(customer)).get(42L));
        assertEquals(CustomerStatus.ACTIVE,
                resolver.customerListStatusesByCustomerId(List.of(customer)).get(42L));
    }

    @Test
    void groupDtoStatus_isOverriddenByBlacklistRestriction() {
        GroupDto dto = GroupDto.builder().status(GroupStatus.ACTIVE).build();

        GroupDto result = resolver.withCoverEligibility(dto, CustomerStatus.BLACKLISTED);

        assertEquals(GroupStatus.BLACKLISTED, result.getStatus());
        assertEquals(CustomerStatus.BLACKLISTED, result.getCoverRestriction());
        assertFalse(result.isEligibleForCover());
    }

    @Test
    void organizationDtoStatus_isOverriddenByPendingWhitelistRestriction() {
        OrganizationDto dto = OrganizationDto.builder().status(OrganizationStatus.ACTIVE).build();

        OrganizationDto result = resolver.withCoverEligibility(dto, CustomerStatus.PENDING_WHITELIST);

        assertEquals(OrganizationStatus.PENDING_WHITELIST, result.getStatus());
        assertEquals(CustomerStatus.PENDING_WHITELIST, result.getCoverRestriction());
        assertFalse(result.isEligibleForCover());
    }

    @Test
    void organizationListItemStatus_preservesStoredStatusWithoutRestriction() {
        OrganizationListItemDto dto = OrganizationListItemDto.builder().status(OrganizationStatus.INACTIVE).build();

        OrganizationListItemDto result = resolver.withCoverEligibility(dto, null);

        assertEquals(OrganizationStatus.INACTIVE, result.getStatus());
        assertNull(result.getCoverRestriction());
        assertTrue(result.isEligibleForCover());
    }

    // The sibling resolver: name/reference lookup for the blacklist list views, batched to avoid N+1.
    @Nested
    class CustomerDetails {
        private CustomerRepository customerRepository;
        private GroupRepository groupRepository;
        private OrganizationRepository organizationRepository;
        private BlacklistCustomerDetailsResolver detailsResolver;

        @BeforeEach
        void setUp() {
            customerRepository = mock(CustomerRepository.class);
            groupRepository = mock(GroupRepository.class);
            organizationRepository = mock(OrganizationRepository.class);
            detailsResolver = new BlacklistCustomerDetailsResolver(customerRepository, groupRepository, organizationRepository);
        }

        @Test
        void detailsByRequestId_resolvesNameAndReferencePerCustomerType() {
            Customer detailsCustomer = Customer.builder().firstName("Jane").lastName("Doe").userNumber("BA-100").build();
            detailsCustomer.setId(100L);
            Group group = Group.builder().name("Savings Group").reference("GRP-200").build();
            group.setId(200L);
            Organization organization = Organization.builder().name("Acme Ltd").reference("ORG-300").build();
            organization.setId(300L);
            when(customerRepository.findAllById(anyIterable())).thenReturn(List.of(detailsCustomer));
            when(groupRepository.findAllById(anyIterable())).thenReturn(List.of(group));
            when(organizationRepository.findAllById(anyIterable())).thenReturn(List.of(organization));

            Map<Long, BlacklistCustomerDetails> details = detailsResolver.detailsByRequestId(List.of(
                    request(1L, BlacklistCustomerType.INDIVIDUAL, 100L),
                    request(2L, BlacklistCustomerType.GROUP, 200L),
                    request(3L, BlacklistCustomerType.ORGANIZATION, 300L)));

            assertEquals(new BlacklistCustomerDetails("Jane Doe", "BA-100"), details.get(1L));
            assertEquals(new BlacklistCustomerDetails("Savings Group", "GRP-200"), details.get(2L));
            assertEquals(new BlacklistCustomerDetails("Acme Ltd", "ORG-300"), details.get(3L));
        }

        // The N+1 guard: many customer requests must still be a single findAllById, and a kind that is
        // absent from the page must not be queried at all.
        @Test
        void detailsByRequestId_batchesOneQueryPerCustomerTypeAndSkipsAbsentTypes() {
            Customer first = Customer.builder().firstName("A").userNumber("BA-1").build();
            first.setId(1L);
            Customer second = Customer.builder().firstName("B").userNumber("BA-2").build();
            second.setId(2L);
            when(customerRepository.findAllById(anyIterable())).thenReturn(List.of(first, second));

            Map<Long, BlacklistCustomerDetails> details = detailsResolver.detailsByRequestId(List.of(
                    request(10L, BlacklistCustomerType.INDIVIDUAL, 1L),
                    request(11L, BlacklistCustomerType.FOREIGNER, 2L)));

            assertEquals(2, details.size());
            verify(customerRepository, times(1)).findAllById(anyIterable());
            verify(groupRepository, never()).findAllById(anyIterable());
            verify(organizationRepository, never()).findAllById(anyIterable());
        }

        @Test
        void detailsByRequestId_omitsRequestsWhoseCustomerNoLongerExists() {
            when(customerRepository.findAllById(anyIterable())).thenReturn(List.of());

            Map<Long, BlacklistCustomerDetails> details = detailsResolver.detailsByRequestId(List.of(
                    request(5L, BlacklistCustomerType.INDIVIDUAL, 999L)));

            assertFalse(details.containsKey(5L));
        }

        private CustomerBlacklistRequest request(Long id, BlacklistCustomerType customerType, Long customerId) {
            CustomerBlacklistRequest request = CustomerBlacklistRequest.builder()
                    .customerId(customerId)
                    .customerType(customerType)
                    .requestType(BlacklistRequestType.BLACKLIST)
                    .status(BlacklistRequestStatus.PENDING)
                    .reason(RestrictionReason.FRAUD)
                    .createdBy("maker.one")
                    .build();
            request.setId(id);
            return request;
        }
    }
}
