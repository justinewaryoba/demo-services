package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import com.nmb.bancassurance.customers.models.GroupMember;
import com.nmb.bancassurance.customers.repository.projections.CustomerGroupNameProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    Optional<GroupMember> findByGroupIdAndCustomerId(Long groupId, Long customerId);
    Optional<GroupMember> findByGroupIdAndRole(Long groupId, GroupMemberRole role);

    boolean existsByGroupIdAndCustomerId(Long groupId, Long customerId);
    long countByGroupId(Long groupId);

    @Query("""
            SELECT gm.customer.id AS customerId, g.name AS groupName
            FROM GroupMember gm
            JOIN gm.group g
            WHERE gm.customer.id IN :customerIds
              AND g.id <> :excludeGroupId
            ORDER BY g.name
            """)
    List<CustomerGroupNameProjection> findOtherGroupNamesForCustomers(
            @Param("customerIds") List<Long> customerIds,
            @Param("excludeGroupId") Long excludeGroupId);

    @Query(
            value = """
                        SELECT gm FROM GroupMember gm
                        JOIN FETCH gm.customer c
                        WHERE gm.group.id = :groupId
                        AND (:query IS NULL OR :query = ''
                            OR LOWER(CONCAT(
                                COALESCE(c.firstName, ''), ' ',
                                COALESCE(c.middleName, ''), ' ',
                                COALESCE(c.lastName, ''), ' ',
                                COALESCE(c.username, '')
                            )) LIKE LOWER(CONCAT('%', REPLACE(:query, ' ', '%'), '%'))
                            OR EXISTS (
                                SELECT p FROM PhoneNumber p
                                WHERE p.customer = c
                                AND LOWER(p.number) LIKE LOWER(CONCAT('%', :query, '%'))
                            )
                            OR EXISTS (
                                SELECT a FROM Account a
                                WHERE a.customer = c
                                AND a.deletedAt IS NULL
                                AND (
                                    LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.accountHolderName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.bankName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.branchCode, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.accountClass, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                )
                            ))
                        ORDER BY CASE WHEN gm.role = com.nmb.bancassurance.customers.enumeration.GroupMemberRole.CHAIRPERSON THEN 0 ELSE 1 END ASC,
                                 gm.joinedAt DESC, c.firstName ASC
                    """,
            countQuery = """
                        SELECT COUNT(gm) FROM GroupMember gm
                        JOIN gm.customer c
                        WHERE gm.group.id = :groupId
                        AND (:query IS NULL OR :query = ''
                            OR LOWER(CONCAT(
                                COALESCE(c.firstName, ''), ' ',
                                COALESCE(c.middleName, ''), ' ',
                                COALESCE(c.lastName, ''), ' ',
                                COALESCE(c.username, '')
                            )) LIKE LOWER(CONCAT('%', REPLACE(:query, ' ', '%'), '%'))
                            OR EXISTS (
                                SELECT p FROM PhoneNumber p
                                WHERE p.customer = c
                                AND LOWER(p.number) LIKE LOWER(CONCAT('%', :query, '%'))
                            )
                            OR EXISTS (
                                SELECT a FROM Account a
                                WHERE a.customer = c
                                AND a.deletedAt IS NULL
                                AND (
                                    LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.accountHolderName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.bankName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.branchCode, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                    OR LOWER(COALESCE(a.accountClass, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                                )
                            ))
                    """
    )
    Page<GroupMember> findGroupMembers(@Param("groupId") Long groupId, @Param("query") String query, Pageable pageable);

    @Query("""
            SELECT gm FROM GroupMember gm
            JOIN FETCH gm.customer c
            LEFT JOIN FETCH c.identifications
            WHERE gm.group.id = :groupId
            AND c.id IN :membersId
            ORDER BY CASE WHEN gm.role = :memberRole THEN 0 ELSE 1 END ASC,
                     gm.joinedAt DESC, c.firstName ASC
            """)
    List<GroupMember> findMembersByGroupAndMemberIds(
            @Param("groupId") Long groupId,
            @Param("membersId") List<Long> membersId,
            @Param("memberRole") GroupMemberRole role
    );

    @Query("SELECT gm.customer.id FROM GroupMember gm WHERE gm.group.id = :groupId")
    List<Long> findAllMemberIdsByGroupId(@Param("groupId") Long groupId);

    @Query(value = """
            SELECT gm.customer_id
            FROM group_members gm
            JOIN customers c ON c.id = gm.customer_id
            WHERE gm.group_id = :groupId
              AND (:minAge IS NULL OR EXTRACT(YEAR FROM AGE(CURRENT_DATE, c.date_of_birth)) >= :minAge)
              AND (:maxAge IS NULL OR EXTRACT(YEAR FROM AGE(CURRENT_DATE, c.date_of_birth)) <= :maxAge)
            """, nativeQuery = true)
    List<Long> findMemberIdsByGroupIdAndAgeRange(
            @Param("groupId") Long groupId,
            @Param("minAge") Integer minAge,
            @Param("maxAge") Integer maxAge
    );
}
