package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InsurerAccountRepository extends BaseRepository<PartnerAccount> {

    @Query("""
            SELECT pa FROM PartnerAccount pa
            WHERE pa.partner.id = :partnerId
    """)
    Page<PartnerAccount> findAllByPartnerId(Long partnerId, Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(pa) > 0 THEN TRUE ELSE FALSE END FROM PartnerAccount pa
            WHERE pa.partner.id = :partnerId AND pa.accountNumber = :accountNumber
    """)
    boolean existsByPartnerIdAndAccountNumber(@Param("partnerId") Long id, String accountNumber);

    @Query("""
            SELECT pa FROM PartnerAccount pa
            WHERE pa.partner.id = :partnerId AND (
                LOWER(pa.accountName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
                OR LOWER(pa.accountNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            )
    """)
    Page<PartnerAccount> findAllSearchableByPartnerId(Long partnerId, String searchQuery, Pageable pageable);

    @Query("""
            SELECT pa FROM PartnerAccount pa
            WHERE pa.id = :accountId AND pa.partner.id = :partnerId
    """)
    Optional<PartnerAccount> findByIdAndPartnerId(Long accountId, Long partnerId);

    @Query("""
            SELECT CASE WHEN COUNT(pa) > 0 THEN TRUE ELSE FALSE END FROM PartnerAccount pa
            WHERE pa.partner.id = :partnerId
    """)
    boolean existsByPartnerId(Long partnerId);

    @Query("""
            SELECT CASE WHEN COUNT(pa) > 0 THEN TRUE ELSE FALSE END FROM PartnerAccount pa
            WHERE pa.partner.id = :partnerId AND pa.accountNumber = :accountNumber
    """)
    boolean existsByAccountAndPartnerId(String accountNumber, Long partnerId);

    @Query("""
            SELECT CASE WHEN COUNT(pa) > 0 THEN TRUE ELSE FALSE END FROM PartnerAccount pa
            WHERE pa.accountNumber = :accountNumber AND pa.status = :accountStatus AND pa.partner.id <> :partnerId
    """)
    boolean existsByAccountNumberAndStatusAndPartnerIdNot(String accountNumber, AccountStatus accountStatus, Long partnerId);
}
