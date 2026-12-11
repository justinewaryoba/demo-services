package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.OrganizationMemberStatus;
import com.nmb.bancassurance.customers.models.OrganizationMember;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, Long> {
    Optional<OrganizationMember> findByOrganizationIdAndCustomerId(Long organizationId, Long customerId);
    boolean existsByOrganizationIdAndCustomerId(Long organizationId, Long customerId);
    long countByOrganizationId(Long organizationId);
    default long countByOrganizationCustomerIdAndStatus(Long organizationId, OrganizationMemberStatus status) {
        return countByOrganizationId(organizationId);
    }
    Page<OrganizationMember> findByOrganizationId(Long organizationId, Pageable pageable);

    @Query(
            value = """
                    SELECT DISTINCT om FROM OrganizationMember om
                    JOIN FETCH om.customer c
                    LEFT JOIN c.phoneNumbers p
                    WHERE om.organization.id = :organizationId
                      AND (:query IS NULL OR :query = ''
                           OR LOWER(CONCAT(
                               COALESCE(c.firstName, ''), ' ',
                               COALESCE(c.middleName, ''), ' ',
                               COALESCE(c.lastName, '')
                           )) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.firstName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.middleName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.lastName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.userNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR EXISTS (
                               SELECT 1 FROM Account a
                               WHERE a.customer = c
                                 AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           )
                           OR EXISTS (
                               SELECT 1 FROM EmailAddress e
                               WHERE e.customer = c
                                 AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           )
                      )
                    ORDER BY om.createdAt DESC, c.firstName ASC
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT om) FROM OrganizationMember om
                    JOIN om.customer c
                    LEFT JOIN c.phoneNumbers p
                    WHERE om.organization.id = :organizationId
                      AND (:query IS NULL OR :query = ''
                           OR LOWER(CONCAT(
                               COALESCE(c.firstName, ''), ' ',
                               COALESCE(c.middleName, ''), ' ',
                               COALESCE(c.lastName, '')
                           )) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.firstName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.middleName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.lastName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(c.userNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(p.number, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR EXISTS (
                               SELECT 1 FROM Account a
                               WHERE a.customer = c
                                 AND LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           )
                           OR EXISTS (
                               SELECT 1 FROM EmailAddress e
                               WHERE e.customer = c
                                 AND LOWER(COALESCE(e.email, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                           )
                      )
                    """
    )
    Page<OrganizationMember> findOrganizationMembers(@Param("organizationId") Long organizationId, @Param("query") String query, Pageable pageable);
}
