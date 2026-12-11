package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerDeceasedStatusRequest;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerDeceasedStatusRequestRepository extends BaseRepository<CustomerDeceasedStatusRequest> {
    Optional<CustomerDeceasedStatusRequest> findByIdAndDeletedAtIsNull(Long requestId);

    @EntityGraph(attributePaths = "customer")
    Page<CustomerDeceasedStatusRequest> findByStatusAndActionAndDeletedAtIsNull(DeceasedStatusRequestStatus status, DeceasedStatusAction action, Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    Page<CustomerDeceasedStatusRequest> findByStatusInAndActionAndDeletedAtIsNull(Collection<DeceasedStatusRequestStatus> statuses,
                                                                                  DeceasedStatusAction action,
                                                                                  Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    @Query("""
     SELECT request FROM CustomerDeceasedStatusRequest request
     WHERE request.deletedAt IS NULL
       AND request.customer.isDeceased = true
       AND request.action = :markAction
       AND request.status = :approvedStatus
       AND request.id = (
             SELECT MAX(latest.id) FROM CustomerDeceasedStatusRequest latest
             WHERE latest.deletedAt IS NULL
               AND latest.customer = request.customer
               AND latest.action = :markAction
               AND latest.status = :approvedStatus
       )
     """)
    Page<CustomerDeceasedStatusRequest> findCurrentlyDeceased(@Param("markAction") DeceasedStatusAction markAction, @Param("approvedStatus") DeceasedStatusRequestStatus approvedStatus, Pageable pageable);

    List<CustomerDeceasedStatusRequest> findByCustomerAndStatusInAndDeletedAtIsNull(Customer customer, Collection<DeceasedStatusRequestStatus> statuses);

    Optional<CustomerDeceasedStatusRequest> findFirstByCustomerAndActionAndStatusAndDeletedAtIsNullOrderByIdDesc(Customer customer, DeceasedStatusAction action, DeceasedStatusRequestStatus status);

    Optional<CustomerDeceasedStatusRequest> findByCustomerIdAndSourceAndSourceReferenceAndDeletedAtIsNull(Long customerId, DeceasedStatusRequestSource source, String sourceReference);

    boolean existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(Long customerId, DeceasedStatusAction action, Collection<DeceasedStatusRequestStatus> statuses);

    @Query("""
     SELECT request.customer.id FROM CustomerDeceasedStatusRequest request
     WHERE request.customer.id IN :customerIds
       AND request.action = :action
       AND request.status IN :statuses
       AND request.deletedAt IS NULL
     """)
    List<Long> findCustomerIdsWithRequest(@Param("customerIds") Collection<Long> customerIds, @Param("action") DeceasedStatusAction action, @Param("statuses") Collection<DeceasedStatusRequestStatus> statuses);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
     UPDATE CustomerDeceasedStatusRequest request
     SET request.status = :status,
         request.reviewedBy = :reviewedBy,
         request.remarks = :remarks,
         request.updatedAt = CURRENT_TIMESTAMP
     WHERE request.id = :requestId
       AND request.deletedAt IS NULL
       AND request.status = :pendingStatus
     """)
    int updatePendingDecision(@Param("requestId") Long requestId, @Param("status") DeceasedStatusRequestStatus status, @Param("reviewedBy") String reviewedBy, @Param("remarks") String remarks, @Param("pendingStatus") DeceasedStatusRequestStatus pendingStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
     UPDATE CustomerDeceasedStatusRequest request
     SET request.status = :status,
         request.fileId = :fileId,
         request.fileUrl = :fileUrl,
         request.updatedAt = CURRENT_TIMESTAMP
     WHERE request.id = :requestId
       AND request.deletedAt IS NULL
       AND request.status = :expectedStatus
     """)
    int updateResubmittedEvidence(@Param("requestId") Long requestId, @Param("status") DeceasedStatusRequestStatus status, @Param("fileId") Long fileId, @Param("fileUrl") String fileUrl, @Param("expectedStatus") DeceasedStatusRequestStatus expectedStatus);
}
