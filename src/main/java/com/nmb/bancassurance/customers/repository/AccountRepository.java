package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends BaseRepository<Account> {

    @Query("SELECT a FROM Account a WHERE a.customer.id = :customerId AND a.deletedAt IS NULL")
    List<Account> findAllCustomerAccounts(@Param("customerId") Long customerId);

    @Query("""
            SELECT a FROM Account a
            WHERE a.group.id = :groupId
            AND a.deletedAt IS NULL
            AND (
                :searchQuery IS NULL
                OR TRIM(:searchQuery) = ''
                OR LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.accountHolderName, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.bankName, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.branchCode, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.accountClass, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            )
            """)
    Page<Account> findGroupAccounts(@Param("groupId") Long groupId, @Param("searchQuery") String searchQuery, Pageable pageable);

    Optional<Account> findFirstByGroupIdAndDeletedAtIsNull(Long groupId);

    boolean existsByAccountNumberAndGroupIsNotNull(String accountNumber);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.group IS NOT NULL
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveGroupAccountByAccountNumber(@Param("accountNumber") String accountNumber);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.customer.id = :customerId
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveCustomerAccount(@Param("accountNumber") String accountNumber, @Param("customerId") Long customerId);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.customer IS NOT NULL
            AND a.customer.id <> :customerId
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveAccountOwnedByAnotherCustomer(
            @Param("accountNumber") String accountNumber,
            @Param("customerId") Long customerId);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.group IS NOT NULL
            AND a.id <> :accountId
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveGroupAccountByAccountNumberExcludingId(
            @Param("accountNumber") String accountNumber,
            @Param("accountId") Long accountId
    );

    @Query("""
            SELECT a FROM Account a
            WHERE a.group.id = :groupId
            AND a.id = :accountId
            AND a.deletedAt IS NULL
            """)
    Optional<Account> findGroupAccountById(@Param("groupId") Long groupId, @Param("accountId") Long accountId);

    @Query("""
        SELECT a FROM Account a
        JOIN a.customer c
        WHERE c.id = :customerId AND a.id = :accountId
        AND a.deletedAt IS NULL
    """)
    Optional<Account> findCustomerAccountById(@Param("customerId") Long customerId, Long accountId);

    @Query("SELECT a FROM Account a WHERE a.accountNumber = :accountNumber")
    Account findByAccountNumber(String accountNumber);

    List<Account> findByOrganizationIdAndDeletedAtIsNull(Long organizationId);

    Optional<Account> findByIdAndOrganizationIdAndDeletedAtIsNull(Long id, Long organizationId);

    @Query("""
            SELECT a FROM Account a
            WHERE a.organization.id = :organizationId
            AND a.deletedAt IS NULL
            AND (
                :searchQuery IS NULL
                OR TRIM(:searchQuery) = ''
                OR LOWER(COALESCE(a.accountNumber, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.accountHolderName, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.bankName, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(COALESCE(a.accountClass, '')) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            )
            """)
    Page<Account> findOrganizationAccounts(@Param("organizationId") Long organizationId,
                                           @Param("searchQuery") String searchQuery, Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.organization IS NOT NULL
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveOrganizationAccountByAccountNumber(@Param("accountNumber") String accountNumber);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Account a
            WHERE a.accountNumber = :accountNumber
            AND a.organization IS NOT NULL
            AND a.organization.id <> :organizationId
            AND a.deletedAt IS NULL
            """)
    boolean existsActiveOrganizationAccountByAccountNumberExcludingOrganizationId(
            @Param("accountNumber") String accountNumber,
            @Param("organizationId") Long organizationId);
}
