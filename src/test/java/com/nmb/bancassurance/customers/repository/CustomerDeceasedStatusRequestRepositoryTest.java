package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
@Transactional
class CustomerDeceasedStatusRequestRepositoryTest {

    @Autowired
    private CustomerDeceasedStatusRequestRepository deceasedStatusRequestRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void saveAndFlush_persistsTheEvidenceAndSourceReferenceColumns() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest saved = deceasedStatusRequestRepository.saveAndFlush(automaticRequest(customer, "REF-001"));

        CustomerDeceasedStatusRequest reloaded = deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(saved.getId()).orElseThrow();
        assertEquals(customer.getId(), reloaded.getCustomer().getId());
        assertEquals(DeceasedStatusAction.MARK_DECEASED, reloaded.getAction());
        assertEquals(DeceasedStatusRequestSource.AUTOMATIC, reloaded.getSource());
        assertEquals(DeceasedStatusRequestStatus.APPROVED, reloaded.getStatus());
        assertEquals(10L, reloaded.getFileId());
        assertEquals("https://media/10", reloaded.getFileUrl());
        assertEquals("REF-001", reloaded.getSourceReference());
    }

    @Test
    void databaseRejectsASecondPendingRequestForTheSameCustomer() {
        Customer customer = givenCustomer();
        deceasedStatusRequestRepository.save(pendingManualRequest(customer));
        deceasedStatusRequestRepository.save(pendingManualRequest(customer));

        assertThrows(DataIntegrityViolationException.class, deceasedStatusRequestRepository::flush);
    }

    @Test
    void databaseRejectsADuplicateAutomaticRecordForTheSameSourceReference() {
        Customer customer = givenCustomer();
        deceasedStatusRequestRepository.save(automaticRequest(customer, "REF-DUP"));
        deceasedStatusRequestRepository.save(automaticRequest(customer, "REF-DUP"));

        assertThrows(DataIntegrityViolationException.class, deceasedStatusRequestRepository::flush);
    }

    @Test
    void databaseAllowsAutomaticRecordsForDifferentSourceReferences() {
        Customer customer = givenCustomer();
        deceasedStatusRequestRepository.save(automaticRequest(customer, "REF-A"));
        deceasedStatusRequestRepository.saveAndFlush(automaticRequest(customer, "REF-B"));

        long stored = deceasedStatusRequestRepository
         .findByStatusAndActionAndDeletedAtIsNull(
          DeceasedStatusRequestStatus.APPROVED, DeceasedStatusAction.MARK_DECEASED, PageRequest.of(0, 200))
         .getContent().stream()
         .filter(request -> customer.getId().equals(request.getCustomer().getId()))
         .count();
        assertEquals(2, stored);
    }

    @Test
    void databaseRejectsAnAutomaticRecordWithoutASourceReference() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest recordWithoutReference = automaticRequest(customer, null);

        assertThrows(DataIntegrityViolationException.class,
         () -> deceasedStatusRequestRepository.saveAndFlush(recordWithoutReference));
    }

    @Test
    void findByCustomerIdAndSourceAndSourceReference_returnsTheAutomaticRecord() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest saved = deceasedStatusRequestRepository.saveAndFlush(automaticRequest(customer, "REF-FIND"));

        Optional<CustomerDeceasedStatusRequest> found = deceasedStatusRequestRepository
         .findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(
          customer.getId(), DeceasedStatusRequestSource.AUTOMATIC, "REF-FIND");

        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
    }

    @Test
    void findByStatus_returnsPendingRequestsForTheChecker() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest pending = deceasedStatusRequestRepository.saveAndFlush(pendingManualRequest(customer));

        Page<CustomerDeceasedStatusRequest> found = deceasedStatusRequestRepository
         .findByStatusAndActionAndDeletedAtIsNull(
          DeceasedStatusRequestStatus.PENDING, DeceasedStatusAction.MARK_DECEASED, PageRequest.of(0, 200));

        assertEquals(1, found.getContent().stream().filter(request -> pending.getId().equals(request.getId())).count());
    }

    @Test
    void findByStatusInAndAction_returnsRevisionRequestedRequestsForThePendingQueue() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest revisionRequested = pendingManualRequest(customer);
        revisionRequested.setStatus(DeceasedStatusRequestStatus.REVISION_REQUESTED);
        CustomerDeceasedStatusRequest saved = deceasedStatusRequestRepository.saveAndFlush(revisionRequested);

        Page<CustomerDeceasedStatusRequest> found = deceasedStatusRequestRepository
         .findByStatusInAndActionAndDeletedAtIsNull(
          DeceasedStatusRequestStatus.OPEN_STATUSES, DeceasedStatusAction.MARK_DECEASED, PageRequest.of(0, 200));

        assertEquals(1, found.getContent().stream().filter(request -> saved.getId().equals(request.getId())).count());
    }

    @Test
    void findFirstByCustomerAndActionAndStatus_returnsTheLatestApprovedMark() {
        Customer customer = givenCustomer();
        deceasedStatusRequestRepository.saveAndFlush(automaticRequest(customer, "REF-1"));
        CustomerDeceasedStatusRequest latest = deceasedStatusRequestRepository.saveAndFlush(automaticRequest(customer, "REF-2"));

        Optional<CustomerDeceasedStatusRequest> found = deceasedStatusRequestRepository
         .findFirstByCustomerAndActionAndStatusAndDeletedAtIsNullOrderByIdDesc(
          customer, DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED);

        assertTrue(found.isPresent());
        assertEquals(latest.getId(), found.get().getId());
    }

    @Test
    void updatePendingDecision_movesAPendingRequestToRevisionRequested() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest pending = deceasedStatusRequestRepository.saveAndFlush(pendingManualRequest(customer));

        int updated = deceasedStatusRequestRepository.updatePendingDecision(
         pending.getId(), DeceasedStatusRequestStatus.REVISION_REQUESTED, "checker.two", "Attachment illegible",
         DeceasedStatusRequestStatus.PENDING);

        assertEquals(1, updated);
        CustomerDeceasedStatusRequest reloaded = deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(pending.getId()).orElseThrow();
        assertEquals(DeceasedStatusRequestStatus.REVISION_REQUESTED, reloaded.getStatus());
        assertEquals("checker.two", reloaded.getReviewedBy());
        assertEquals("Attachment illegible", reloaded.getRemarks());
    }

    @Test
    void updatePendingDecision_doesNothingWhenTheRequestIsNotInTheExpectedStatus() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest pending = deceasedStatusRequestRepository.saveAndFlush(pendingManualRequest(customer));

        int updated = deceasedStatusRequestRepository.updatePendingDecision(
         pending.getId(), DeceasedStatusRequestStatus.APPROVED, "checker.two", null,
         DeceasedStatusRequestStatus.REVISION_REQUESTED);

        assertEquals(0, updated);
    }

    @Test
    void updateResubmittedEvidence_reopensARevisionRequestWithTheNewAttachment() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest awaiting = deceasedStatusRequestRepository.saveAndFlush(revisionRequestedRequest(customer));

        int updated = deceasedStatusRequestRepository.updateResubmittedEvidence(
         awaiting.getId(), DeceasedStatusRequestStatus.PENDING, 20L, "https://media/20",
         DeceasedStatusRequestStatus.REVISION_REQUESTED);

        assertEquals(1, updated);
        CustomerDeceasedStatusRequest reloaded = deceasedStatusRequestRepository.findByIdAndDeletedAtIsNull(awaiting.getId()).orElseThrow();
        assertEquals(DeceasedStatusRequestStatus.PENDING, reloaded.getStatus());
        assertEquals(20L, reloaded.getFileId());
        assertEquals("https://media/20", reloaded.getFileUrl());
        assertEquals("Death certificate received", reloaded.getReason());
    }

    @Test
    void databaseRejectsAPendingRequestWhileAnotherIsAwaitingRevision() {
        Customer customer = givenCustomer();
        deceasedStatusRequestRepository.save(revisionRequestedRequest(customer));
        deceasedStatusRequestRepository.save(pendingManualRequest(customer));

        assertThrows(DataIntegrityViolationException.class, deceasedStatusRequestRepository::flush);
    }

    @Test
    void openStatusQueries_treatARevisionRequestAsStillOpen() {
        Customer customer = givenCustomer();
        CustomerDeceasedStatusRequest awaiting = deceasedStatusRequestRepository.saveAndFlush(revisionRequestedRequest(customer));

        assertEquals(1, deceasedStatusRequestRepository
         .findByCustomerAndStatusInAndDeletedAtIsNull(customer, DeceasedStatusRequestStatus.OPEN_STATUSES)
         .stream().filter(request -> awaiting.getId().equals(request.getId())).count());
        assertTrue(deceasedStatusRequestRepository.existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(
         customer.getId(), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES));
        assertTrue(deceasedStatusRequestRepository.findCustomerIdsWithRequest(
         List.of(customer.getId()), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES)
         .contains(customer.getId()));
    }

    @Test
    void findCurrentlyDeceased_returnsApprovedMarksOnlyForCustomersStillFlaggedDeceased() {
        Customer deceased = givenDeceasedCustomer();
        deceasedStatusRequestRepository.saveAndFlush(automaticRequest(deceased, "REF-DECEASED"));
        Customer reversed = givenCustomer();
        deceasedStatusRequestRepository.saveAndFlush(automaticRequest(reversed, "REF-REVERSED"));

        Page<CustomerDeceasedStatusRequest> page = deceasedStatusRequestRepository.findCurrentlyDeceased(
         DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.APPROVED, PageRequest.of(0, 200));

        assertTrue(page.getContent().stream().anyMatch(request -> deceased.getId().equals(request.getCustomer().getId())));
        assertTrue(page.getContent().stream().noneMatch(request -> reversed.getId().equals(request.getCustomer().getId())));
    }

    private Customer givenCustomer() {
        Customer customer = Customer.builder().clientType(ClientType.INDIVIDUAL).build();
        customer.setUsername("deceased-test-" + System.nanoTime());
        return customerRepository.save(customer);
    }

    private Customer givenDeceasedCustomer() {
        Customer customer = Customer.builder().clientType(ClientType.INDIVIDUAL).build();
        customer.setUsername("deceased-test-" + System.nanoTime());
        customer.setIsDeceased(Boolean.TRUE);
        return customerRepository.save(customer);
    }

    private CustomerDeceasedStatusRequest pendingManualRequest(Customer customer) {
        return CustomerDeceasedStatusRequest.builder()
         .customer(customer)
         .action(DeceasedStatusAction.MARK_DECEASED)
         .source(DeceasedStatusRequestSource.MANUAL)
         .status(DeceasedStatusRequestStatus.PENDING)
         .fileId(10L)
         .fileUrl("https://media/10")
         .reason("Death certificate received")
         .createdBy("maker.one")
         .build();
    }

    private CustomerDeceasedStatusRequest revisionRequestedRequest(Customer customer) {
        CustomerDeceasedStatusRequest request = pendingManualRequest(customer);
        request.setStatus(DeceasedStatusRequestStatus.REVISION_REQUESTED);
        request.setReviewedBy("checker.two");
        request.setRemarks("Attachment illegible");
        return request;
    }

    private CustomerDeceasedStatusRequest automaticRequest(Customer customer, String sourceReference) {
        return CustomerDeceasedStatusRequest.builder()
         .customer(customer)
         .action(DeceasedStatusAction.MARK_DECEASED)
         .source(DeceasedStatusRequestSource.AUTOMATIC)
         .status(DeceasedStatusRequestStatus.APPROVED)
         .fileId(10L)
         .fileUrl("https://media/10")
         .sourceReference(sourceReference)
         .reason("Death confirmed during claim intimation")
         .createdBy("automatic-source")
         .build();
    }
}
