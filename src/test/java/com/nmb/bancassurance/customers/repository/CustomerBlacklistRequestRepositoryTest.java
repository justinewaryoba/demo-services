package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.Organization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "app.config.sync.permissions.enabled=false",
        "app.config.sync.relationship.enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
@Transactional
class CustomerBlacklistRequestRepositoryTest {

    private static final Set<BlacklistCustomerType> CUSTOMER_TYPES =
     Set.of(BlacklistCustomerType.INDIVIDUAL, BlacklistCustomerType.NON_INDIVIDUAL, BlacklistCustomerType.FOREIGNER);

    @Autowired
    private CustomerBlacklistRequestRepository blacklistRequestRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Test
    void findByRequestType_returnsPendingAndDecidedRequestsOfThatType() {
        Customer customer = givenCustomer();
        givenCustomerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        givenCustomerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(
         BlacklistRequestType.BLACKLIST, PageRequest.of(0, 200));

        assertEquals(2, requestsFor(found, customer.getId()));
    }

    @Test
    void findByRequestType_neverMixesBlacklistAndWhitelistRequests() {
        Customer customer = givenCustomer();
        givenCustomerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        givenCustomerRequest(customer, BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(
         BlacklistRequestType.WHITELIST, PageRequest.of(0, 200));

        assertEquals(1, requestsFor(found, customer.getId()));
    }

    @Test
    void findFirstByCustomerIdAndCustomerTypeIn_returnsTheMostRecentRequest() {
        Customer customer = givenCustomer();
        givenCustomerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        CustomerBlacklistRequest latest = givenCustomerRequest(customer, BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        CustomerBlacklistRequest found = blacklistRequestRepository
         .findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(customer.getId(), CUSTOMER_TYPES)
         .orElseThrow();

        assertEquals(latest.getId(), found.getId());
    }

    @Test
    void databaseRejectsASecondPendingRequestForTheSameSubject() {
        Customer customer = givenCustomer();
        givenCustomerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);
        givenCustomerRequest(customer, BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        assertThrows(DataIntegrityViolationException.class, blacklistRequestRepository::flush);
    }

    @Test
    void findByRequestType_returnsOrganisationRequests() {
        Organization organisation = givenOrganisation();
        givenOrganisationRequest(organisation, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findByRequestTypeAndDeletedAtIsNull(
         BlacklistRequestType.BLACKLIST, PageRequest.of(0, 200));

        assertEquals(1, organisationRequestsFor(found, organisation.getId()));
    }

    @Test
    void findCurrentlyBlacklisted_returnsCurrentlyBlacklistedRowsAcrossSubjects() {
        Customer blacklistedCustomer = givenCustomer();
        Organization blacklistedOrganisation = givenOrganisation();
        Customer pendingWhitelistCustomer = givenCustomer();

        CustomerBlacklistRequest customerRow = givenCustomerRequest(blacklistedCustomer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        CustomerBlacklistRequest organisationRow = givenOrganisationRequest(blacklistedOrganisation, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);
        givenCustomerRequest(pendingWhitelistCustomer, BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findCurrentlyBlacklisted(
         BlacklistRequestType.BLACKLIST, BlacklistRequestType.WHITELIST,
         BlacklistRequestStatus.APPROVED, BlacklistRequestStatus.REJECTED,
         PageRequest.of(0, 200));

        assertEquals(1, found.getContent().stream().filter(request -> customerRow.getId().equals(request.getId())).count());
        assertEquals(1, found.getContent().stream().filter(request -> organisationRow.getId().equals(request.getId())).count());
        assertEquals(0, found.getContent().stream()
         .filter(request -> pendingWhitelistCustomer.getId().equals(request.getCustomerId())
          && CUSTOMER_TYPES.contains(request.getCustomerType()))
         .count());
    }

    @Test
    void findLatestPendingByRequestType_returnsPendingWhitelistRowsAndExcludesBlacklisted() {
        Customer pendingWhitelist = givenCustomer();
        Customer blacklisted = givenCustomer();
        CustomerBlacklistRequest pendingRow = givenCustomerRequest(pendingWhitelist, BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING);
        givenCustomerRequest(blacklisted, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.APPROVED);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findLatestPendingByRequestType(
         BlacklistRequestType.WHITELIST, BlacklistRequestStatus.PENDING, PageRequest.of(0, 200));

        assertEquals(1, found.getContent().stream().filter(request -> pendingRow.getId().equals(request.getId())).count());
        assertEquals(0, found.getContent().stream()
         .filter(request -> blacklisted.getId().equals(request.getCustomerId())
          && CUSTOMER_TYPES.contains(request.getCustomerType()))
         .count());
    }

    @Test
    void findLatestPendingByRequestType_returnsPendingBlacklistRows() {
        Customer pendingBlacklist = givenCustomer();
        CustomerBlacklistRequest pendingRow = givenCustomerRequest(pendingBlacklist, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);

        Page<CustomerBlacklistRequest> found = blacklistRequestRepository.findLatestPendingByRequestType(
         BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING, PageRequest.of(0, 200));

        assertEquals(1, found.getContent().stream().filter(request -> pendingRow.getId().equals(request.getId())).count());
    }

    // Proves the attachment columns (file_id, file_url) folded onto the request table persist.
    @Test
    void saveAndFlush_persistsTheAttachmentColumns() {
        Customer customer = givenCustomer();
        CustomerBlacklistRequest request = customerRequest(customer, BlacklistRequestType.BLACKLIST, BlacklistRequestStatus.PENDING);
        request.setFileId(10L);
        request.setFileUrl("https://media/10");

        CustomerBlacklistRequest saved = blacklistRequestRepository.saveAndFlush(request);

        CustomerBlacklistRequest reloaded = blacklistRequestRepository.findByIdAndDeletedAtIsNull(saved.getId()).orElseThrow();
        assertEquals(10L, reloaded.getFileId());
        assertEquals("https://media/10", reloaded.getFileUrl());
    }

    // Each test asserts only on the rows it created; counting the whole table would couple tests.
    private long requestsFor(Page<CustomerBlacklistRequest> page, Long customerId) {
        return page.getContent().stream()
         .filter(request -> customerId.equals(request.getCustomerId()))
         .filter(request -> CUSTOMER_TYPES.contains(request.getCustomerType()))
         .count();
    }

    private long organisationRequestsFor(Page<CustomerBlacklistRequest> page, Long organisationId) {
        return page.getContent().stream()
         .filter(request -> organisationId.equals(request.getCustomerId()))
         .filter(request -> BlacklistCustomerType.ORGANIZATION.equals(request.getCustomerType()))
         .count();
    }

    private Organization givenOrganisation() {
        Organization organisation = Organization.builder()
         .name("Blacklist Test Organisation")
         .reference("BLK-ORG-" + System.nanoTime())
         .status(OrganizationStatus.ACTIVE)
         .build();
        return organizationRepository.save(organisation);
    }

    private Customer givenCustomer() {
        Customer customer = Customer.builder().clientType(ClientType.INDIVIDUAL).build();
        customer.setUsername("blacklist-test-" + System.nanoTime());
        return customerRepository.save(customer);
    }

    private CustomerBlacklistRequest givenCustomerRequest(Customer customer, BlacklistRequestType type, BlacklistRequestStatus status) {
        return blacklistRequestRepository.save(customerRequest(customer, type, status));
    }

    private CustomerBlacklistRequest givenOrganisationRequest(Organization organisation, BlacklistRequestType type, BlacklistRequestStatus status) {
        return blacklistRequestRepository.save(subjectRequest(organisation.getId(), BlacklistCustomerType.ORGANIZATION, type, status));
    }

    private CustomerBlacklistRequest customerRequest(Customer customer, BlacklistRequestType type, BlacklistRequestStatus status) {
        return subjectRequest(customer.getId(), BlacklistCustomerType.INDIVIDUAL, type, status);
    }

    private CustomerBlacklistRequest subjectRequest(Long customerId, BlacklistCustomerType customerType, BlacklistRequestType type, BlacklistRequestStatus status) {
        return CustomerBlacklistRequest.builder()
         .customerId(customerId)
         .customerType(customerType)
         .requestType(type)
         .status(status)
         .reason(RestrictionReason.FRAUD)
         .createdBy("maker.one")
         .build();
    }
}
