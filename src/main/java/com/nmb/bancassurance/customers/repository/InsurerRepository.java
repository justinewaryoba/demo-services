package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.PartnerType;
import com.nmb.bancassurance.customers.models.Partner;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InsurerRepository extends BaseRepository<Partner> {
    @Query("SELECT p FROM Partner p WHERE p.id = :partnerId AND p.partnerType = :partnerType")
    Optional<Partner> findByIdAndPartnerTypeEquals(@Param("partnerId") Long id, @Param("partnerType") PartnerType partnerType);

    @Query("""
        SELECT DISTINCT p FROM Partner p
        LEFT JOIN p.accounts a
        WHERE p.partnerType = :partnerType
        AND
            (LOWER(p.name) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(p.registrationNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(p.insurerCode) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(a.accountNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(a.accountDescription) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            )
    """)
    Page<Partner> findAllByPartnerType(PartnerType partnerType, String searchQuery, Pageable pageable);

    @Query("""
        SELECT DISTINCT p FROM Partner p
        LEFT JOIN p.accounts a
        WHERE p.id = :partnerId
        AND p.partnerType = :partnerType
        AND
            (LOWER(p.name) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(p.registrationNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(p.insurerCode) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(a.accountNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
             OR LOWER(a.accountDescription) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            )
    """)
    Page<Partner> findByIdAndPartnerType(
            @Param("partnerId") Long partnerId,
            @Param("partnerType") PartnerType partnerType,
            @Param("searchQuery") String searchQuery,
            Pageable pageable);

    @Query("SELECT p FROM Partner p WHERE p.registrationNumber = :registrationNumber")
    Optional<Partner> findByRegistrationNumber(@Param("registrationNumber") String registrationNumber);

    @Query("SELECT p FROM Partner p LEFT JOIN FETCH p.accounts WHERE p.id = :insurerId")
    Optional<Partner> findByIdWithAccounts(@Param("insurerId") Long insurerId);

    @Query("SELECT p FROM Partner p LEFT JOIN FETCH p.accounts WHERE p.id = :insurerId AND p.partnerType = :partnerType")
    Optional<Partner> findByIdWithAccountsAndPartnerType(@Param("insurerId") Long insurerId, @Param("partnerType") PartnerType partnerType);

    @Query("SELECT p FROM Partner p LEFT JOIN FETCH p.accounts WHERE p.insurerCode = :insurerCode AND p.partnerType = :partnerType")
    Optional<Partner> findByInsurerCodeWithAccountsAndPartnerType(@Param("insurerCode") String insurerCode, @Param("partnerType") PartnerType partnerType);

    @Query("SELECT p FROM Partner p WHERE p.insurerCode = :insurerCode AND p.partnerType = :partnerType")
    Optional<Partner> findByInsurerCodeAndPartnerTypeEquals(@Param("insurerCode") String insurerCode, @Param("partnerType") PartnerType partnerType);

    boolean existsByRegistrationNumber(String registrationNumber);

    @Query("SELECT p FROM Partner p WHERE LOWER(p.name) = LOWER(:name)")
    Optional<Partner> findByName(String name);

    @Query("SELECT p FROM Partner p WHERE p.registrationNumber = :registrationNumber AND p.id <> :id")
    Partner findByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    boolean existsByInsurerCodeOrRegistrationNumber(String insurerCode, String registrationNumber);

    @Query("SELECT p.insurerCode FROM Partner p ORDER BY p.insurerCode DESC LIMIT 1")
    String findLastInsurerCode();

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Partner p WHERE p.registrationNumber = :registrationNumber OR p.phoneNumber = :phoneNumber OR p.email = :email")
    boolean findByRegistrationNumberOrPhoneNumberOrEmail(String registrationNumber, String phoneNumber, String email);

    Partner findByInsurerCodeOrRegistrationNumber(String insurerCode, String registrationNumber);
}
