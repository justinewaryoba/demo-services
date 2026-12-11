package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.Relative;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RelativeRepository extends BaseRepository<Relative> {
    @Query("""
        SELECT r FROM Relative r
        WHERE r.customer.id = :customerId
        AND (:searchQuery IS NULL OR LOWER(r.firstName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            OR LOWER(r.lastName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            OR LOWER(r.idNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            OR LOWER(r.middleName) LIKE LOWER(CONCAT('%', :searchQuery, '%'))
            OR LOWER(r.phoneNumber) LIKE LOWER(CONCAT('%', :searchQuery, '%')))
        AND (:relation IS NULL OR LOWER(r.relationship.name) LIKE LOWER(CONCAT('%', :relation, '%')))
        ORDER BY CASE WHEN r.dependentNumber IS NOT NULL THEN 0 ELSE 1 END ASC, r.createdAt DESC
    """)
    Page<Relative> findCustomerRelatives(@Param("customerId") Long customerId, @Param("searchQuery") String search, @Param("relation") String relation, Pageable pageable);

    @Query("""
        SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
        FROM Relative r
        WHERE r.customer.id = :customerId
        AND (r.idNumber = :idNumber OR r.phoneNumber = :phoneNumber OR r.dependentNumber = :dependentNumber)
    """)
    boolean existsByCustomerIdPhoneNumberAndIdNumber(long customerId, String idNumber, String phoneNumber, String dependentNumber);
}
