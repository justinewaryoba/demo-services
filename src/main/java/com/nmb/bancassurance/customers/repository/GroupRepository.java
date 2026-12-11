package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.GroupStatus;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.repository.projections.SegmentTrendStatsProjection;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface GroupRepository extends BaseRepository<Group> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT subject FROM Group subject WHERE subject.id = :groupId AND subject.deletedAt IS NULL")
    Optional<Group> findByIdForRestrictionUpdate(@Param("groupId") Long groupId);

    @Query("""
        SELECT DISTINCT g FROM Group g
        LEFT JOIN FETCH g.district d
        LEFT JOIN FETCH d.region r
        LEFT JOIN FETCH g.ward w
        WHERE (
            :query IS NULL
            OR LOWER(CONCAT(
                COALESCE(g.name, ''), ' ',
                COALESCE(g.reference, ''), ' ',
                COALESCE(g.email, ''), ' ',
                COALESCE(d.name, ''), ' ',
                COALESCE(r.name, '')
           )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING) , '%'))
        )
        AND g.createdAt >= :addedPeriodStart
    """)
    Page<Group> findAllByQuery(@Param("query") String query, @Param("addedPeriodStart") LocalDateTime addedPeriodStart, Pageable pageable);

                               @Query("""
                               SELECT DISTINCT g FROM Group g
                               LEFT JOIN FETCH g.district d
                               LEFT JOIN FETCH d.region r
                               LEFT JOIN FETCH g.ward w
                               WHERE (
                               :query IS NULL
                               OR LOWER(CONCAT(
                               COALESCE(g.name, ''), ' ',
                               COALESCE(g.reference, ''), ' ',
                               COALESCE(g.email, ''), ' ',
                               COALESCE(d.name, ''), ' ',
                               COALESCE(r.name, '')
                               )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING) , '%'))
                               )
                               AND g.createdAt >= :addedPeriodStart
                               AND g.status = :status
                               AND g.id NOT IN (
                               SELECT r.customerId FROM CustomerBlacklistRequest r
                               WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
                               AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                               WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
                               AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
                               )
                               """)
    Page<Group> findAllByQueryAndStatus(@Param("query") String query,
                                        @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                        @Param("status") GroupStatus status,
                                        @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                        @Param("blacklistStates") List<String> blacklistStates,
                                        Pageable pageable);

    @Query("""
        SELECT DISTINCT g FROM Group g
        LEFT JOIN FETCH g.district d
        LEFT JOIN FETCH d.region r
        LEFT JOIN FETCH g.ward w
        WHERE (
            :query IS NULL
            OR LOWER(CONCAT(
                COALESCE(g.name, ''), ' ',
                COALESCE(g.reference, ''), ' ',
                COALESCE(g.email, ''), ' ',
                COALESCE(d.name, ''), ' ',
                COALESCE(r.name, '')
           )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING) , '%'))
        )
        AND g.createdAt >= :addedPeriodStart
    AND g.id IN (
        SELECT r.customerId FROM CustomerBlacklistRequest r
        WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
          AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                       WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
          AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
    )
    """)
    Page<Group> findAllByQueryAndBlacklistState(@Param("query") String query,
                                                @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                                @Param("blacklistStates") List<String> blacklistStates,
                                                Pageable pageable);

    @Query("""
        SELECT g FROM Group g
        LEFT JOIN FETCH g.district d
        LEFT JOIN FETCH d.region r
        LEFT JOIN FETCH g.ward w
        WHERE g.id = :groupId
    """)
    Optional<Group> findByGroupId(Long groupId);

    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    Optional<Group> findFirstByNameIgnoreCaseAndDeletedAtIsNull(String name);

    @Query("SELECT COUNT(g) FROM Group g WHERE g.deletedAt IS NULL")
    long countAllGroups();

    @Query("""
        SELECT COUNT(g) AS totalCustomers,
               COALESCE(SUM(CASE WHEN g.createdAt >= :monthStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisMonth,
               COALESCE(SUM(CASE WHEN g.createdAt >= :quarterStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisQuarter
        FROM Group g
        WHERE g.deletedAt IS NULL
    """)
    SegmentTrendStatsProjection groupTrend(@Param("monthStart") LocalDateTime monthStart, @Param("quarterStart") LocalDateTime quarterStart);
}
