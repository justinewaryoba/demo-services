package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestType;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerBlacklistRequestRepository extends BaseRepository<CustomerBlacklistRequest> {

    Optional<CustomerBlacklistRequest> findByIdAndDeletedAtIsNull(Long requestId);

    Optional<CustomerBlacklistRequest> findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(Long customerId, Collection<BlacklistCustomerType> customerTypes);

    @Query("""
     SELECT cbr FROM CustomerBlacklistRequest cbr
     WHERE cbr.customerId IN :customerIds
       AND cbr.customerType IN :customerTypes
       AND cbr.deletedAt IS NULL
       AND cbr.id = (
             SELECT MAX(l.id) FROM CustomerBlacklistRequest l
             WHERE l.customerId = cbr.customerId AND l.customerType IN :customerTypes AND l.deletedAt IS NULL
       )
     """)
    List<CustomerBlacklistRequest> findLatestRequestsByCustomerIdsAndTypes(@Param("customerIds") List<Long> customerIds, @Param("customerTypes") Collection<BlacklistCustomerType> customerTypes);

    Page<CustomerBlacklistRequest> findByRequestTypeAndDeletedAtIsNull(BlacklistRequestType requestType, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
         UPDATE CustomerBlacklistRequest request
         SET request.status = :status,
             request.reviewedBy = :reviewedBy,
             request.remarks = :remarks,
             request.updatedAt = CURRENT_TIMESTAMP
         WHERE request.id = :requestId
           AND request.deletedAt IS NULL
           AND request.status = :pendingStatus
     """)
    int updatePendingDecision(@Param("requestId") Long requestId, @Param("status") BlacklistRequestStatus status, @Param("reviewedBy") String reviewedBy, @Param("remarks") String remarks, @Param("pendingStatus") BlacklistRequestStatus pendingStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
         UPDATE CustomerBlacklistRequest request
         SET request.status = :status,
             request.fileId = :fileId,
             request.fileUrl = :fileUrl,
             request.reviewedBy = null,
             request.remarks = null,
             request.updatedAt = CURRENT_TIMESTAMP
         WHERE request.id = :requestId
           AND request.deletedAt IS NULL
           AND request.status = :expectedStatus
     """)
    int updateResubmittedEvidence(@Param("requestId") Long requestId, @Param("status") BlacklistRequestStatus status, @Param("fileId") Long fileId, @Param("fileUrl") String fileUrl, @Param("expectedStatus") BlacklistRequestStatus expectedStatus);

    @Query("""
     SELECT cbr FROM CustomerBlacklistRequest cbr
     WHERE cbr.deletedAt IS NULL
       AND cbr.id = (
             SELECT MAX(l.id) FROM CustomerBlacklistRequest l
             WHERE l.deletedAt IS NULL AND l.customerId = cbr.customerId AND l.customerType = cbr.customerType
       )
       AND ((cbr.requestType = :blacklistType AND cbr.status = :approvedStatus)
         OR (cbr.requestType = :whitelistType AND cbr.status = :rejectedStatus))
     """)
    Page<CustomerBlacklistRequest> findCurrentlyBlacklisted(@Param("blacklistType") BlacklistRequestType blacklistType, @Param("whitelistType") BlacklistRequestType whitelistType, @Param("approvedStatus") BlacklistRequestStatus approvedStatus, @Param("rejectedStatus") BlacklistRequestStatus rejectedStatus, Pageable pageable);

    @Query("""
     SELECT cbr FROM CustomerBlacklistRequest cbr
     WHERE cbr.deletedAt IS NULL
       AND cbr.id = (
             SELECT MAX(l.id) FROM CustomerBlacklistRequest l
             WHERE l.deletedAt IS NULL AND l.customerId = cbr.customerId AND l.customerType = cbr.customerType
       )
       AND cbr.requestType = :requestType
       AND cbr.status = :pendingStatus
     """)
    Page<CustomerBlacklistRequest> findLatestPendingByRequestType(@Param("requestType") BlacklistRequestType requestType, @Param("pendingStatus") BlacklistRequestStatus pendingStatus, Pageable pageable);
}
