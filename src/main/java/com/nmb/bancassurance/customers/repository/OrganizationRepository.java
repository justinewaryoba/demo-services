package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.OrganizationStatus;
import com.nmb.bancassurance.customers.models.Organization;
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
public interface OrganizationRepository extends BaseRepository<Organization> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT organisation FROM Organization organisation WHERE organisation.id = :organisationId AND organisation.deletedAt IS NULL")
    Optional<Organization> findByIdForRestrictionUpdate(@Param("organisationId") Long organisationId);

    @Query("""
                SELECT o FROM Organization o
                WHERE (
                    :query IS NULL
                    OR LOWER(CONCAT(
                        COALESCE(o.name, ''), ' ',
                        COALESCE(o.reference, ''), ' ',
                        COALESCE(o.email, ''), ' ',
                        COALESCE(o.registrationNumber, '')
                   )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING), '%'))
                )
                AND o.createdAt >= :addedPeriodStart
            """)
    Page<Organization> findAllByQuery(@Param("query") String query, @Param("addedPeriodStart") LocalDateTime addedPeriodStart, Pageable pageable);

                                      @Query("""
                                      SELECT o FROM Organization o
                                      WHERE (
                                      :query IS NULL
                                      OR LOWER(CONCAT(
                                      COALESCE(o.name, ''), ' ',
                                      COALESCE(o.reference, ''), ' ',
                                      COALESCE(o.email, ''), ' ',
                                      COALESCE(o.registrationNumber, '')
                                      )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING), '%'))
                                      )
                                      AND o.createdAt >= :addedPeriodStart
                                      AND o.status = :status
                                      AND o.id NOT IN (
                                      SELECT r.customerId FROM CustomerBlacklistRequest r
                                      WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
                                      AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                                      WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
                                      AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
                                      )
                                      """)
    Page<Organization> findAllByQueryAndStatus(@Param("query") String query,
                                               @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                               @Param("status") OrganizationStatus status,
                                               @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                               @Param("blacklistStates") List<String> blacklistStates,
                                               Pageable pageable);

    @Query("""
                SELECT o FROM Organization o
                WHERE (
                    :query IS NULL
                    OR LOWER(CONCAT(
                        COALESCE(o.name, ''), ' ',
                        COALESCE(o.reference, ''), ' ',
                        COALESCE(o.email, ''), ' ',
                        COALESCE(o.registrationNumber, '')
                   )) ILIKE LOWER(CONCAT('%', CAST(:query AS STRING), '%'))
                )
                AND o.createdAt >= :addedPeriodStart
            AND o.id IN (
                SELECT r.customerId FROM CustomerBlacklistRequest r
                WHERE r.deletedAt IS NULL AND r.customerType IN :blacklistTypes
                  AND r.id IN (SELECT MAX(rl.id) FROM CustomerBlacklistRequest rl
                               WHERE rl.deletedAt IS NULL AND rl.customerType IN :blacklistTypes GROUP BY rl.customerId)
                  AND CONCAT(CAST(r.requestType AS STRING), ':', CAST(r.status AS STRING)) IN :blacklistStates
            )
            """)
    Page<Organization> findAllByQueryAndBlacklistState(@Param("query") String query,
                                                       @Param("addedPeriodStart") LocalDateTime addedPeriodStart,
                                                       @Param("blacklistTypes") Collection<BlacklistCustomerType> blacklistTypes,
                                                       @Param("blacklistStates") List<String> blacklistStates,
                                                       Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    @Query("SELECT COUNT(o) FROM Organization o WHERE o.deletedAt IS NULL")
    long countAllOrganizations();

    @Query("""
                SELECT COUNT(o) AS totalCustomers,
                       COALESCE(SUM(CASE WHEN o.createdAt >= :monthStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisMonth,
                       COALESCE(SUM(CASE WHEN o.createdAt >= :quarterStart THEN 1L ELSE 0L END), 0L) AS totalCustomersAddedThisQuarter
                FROM Organization o
                WHERE o.deletedAt IS NULL
            """)
    SegmentTrendStatsProjection organizationTrend(@Param("monthStart") LocalDateTime monthStart, @Param("quarterStart") LocalDateTime quarterStart);
}
