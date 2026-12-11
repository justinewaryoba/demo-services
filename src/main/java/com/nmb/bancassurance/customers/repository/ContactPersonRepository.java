package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.ContactPerson;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContactPersonRepository extends BaseRepository<ContactPerson> {
    Boolean existsByEmail(@Param("email") String email);
    @Query("SELECT cp FROM ContactPerson cp LEFT JOIN FETCH cp.partner WHERE cp.email = :email")
    Optional<ContactPerson> findByEmailWithQuery(String email);
    @Query("SELECT cp FROM ContactPerson cp WHERE cp.partner.id = :id AND (:searchQuery IS NULL OR (cp.fullName LIKE %:searchQuery%))")
    Page<ContactPerson> findAllByInsurerId(@Param("id") Long id, @Param("searchQuery") String searchQuery, Pageable pageable);
    @Query("SELECT cp FROM ContactPerson cp WHERE cp.partner.id = :insurerId AND (:searchQuery IS NULL OR LOWER(cp.fullName) LIKE LOWER(CONCAT('%', :searchQuery, '%')))")
    Page<ContactPerson> fetchByInsurerIdContactPersons(Long insurerId, String searchQuery, Pageable pageable);
    @Query("""
            SELECT cp FROM ContactPerson cp
            WHERE cp.partner.id = :insurerId
              AND cp.deletedAt IS NULL
              AND cp.email IS NOT NULL
              AND TRIM(cp.email) <> ''
            """)
    List<ContactPerson> findNotificationContactsByInsurerId(@Param("insurerId") Long insurerId);
    @Query("SELECT cp FROM ContactPerson cp WHERE cp.partner.id = :insurerId AND cp.id = :id")
    Optional<ContactPerson> findContactPersonByInsurerIdAndId(Long insurerId, Long id);
    @Query("SELECT CASE WHEN count(cp) > 0 THEN true ELSE false END FROM ContactPerson cp WHERE cp.phone = :phoneNumber")
    boolean isPhoneNumberExists(String phoneNumber);

    @Query("SELECT cp FROM ContactPerson cp WHERE cp.customer.id = :customerId")
    Optional<ContactPerson> findByCustomerId(@Param("customerId") Long customerId);
}
