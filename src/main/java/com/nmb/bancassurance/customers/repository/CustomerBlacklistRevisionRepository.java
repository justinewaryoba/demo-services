package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRevision;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerBlacklistRevisionRepository extends BaseRepository<CustomerBlacklistRevision> {
    List<CustomerBlacklistRevision> findByRequestIdAndDeletedAtIsNullOrderByIdDesc(Long requestId);

    @Query("""
     SELECT revision FROM CustomerBlacklistRevision revision
     WHERE revision.requestId IN :requestIds
       AND revision.status = :status
       AND revision.deletedAt IS NULL
       AND revision.id = (
            SELECT MAX(latest.id) FROM CustomerBlacklistRevision latest
            WHERE latest.requestId = revision.requestId
              AND latest.status = :status
              AND latest.deletedAt IS NULL
       )
     """)
    List<CustomerBlacklistRevision> findLatestByRequestIdsAndStatus(@Param("requestIds") List<Long> requestIds, @Param("status") BlacklistRequestStatus status);
}
