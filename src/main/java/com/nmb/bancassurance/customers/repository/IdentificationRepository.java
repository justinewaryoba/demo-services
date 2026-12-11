package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.Identification;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IdentificationRepository extends BaseRepository<Identification> {
    @Query("""
            SELECT i
            FROM Identification i
            WHERE i.customer IS NOT NULL
              AND LOWER(i.idNumber) = LOWER(:idNumber)
            """)
    Optional<Identification> findByCustomerIdNumber(@Param("idNumber") String idNumber);

    @Query("SELECT i.customer FROM Identification i WHERE i.idNumber = :idNumber")
    Optional<Customer> findCustomerByIdNumber(@Param("idNumber") String idNumber);

    @Query("SELECT i FROM Identification i WHERE i.customer.id = :customerId")
    List<Identification> findByCustomerId(@Param("customerId") Long customerId);

    @Query("""
            SELECT i
            FROM Identification i
            WHERE i.customer.id = :customerId
              AND LOWER(i.idNumber) = LOWER(:idNumber)
            """)
    Optional<Identification> findByCustomerIdAndIdNumber(@Param("customerId") Long customerId, @Param("idNumber") String idNumber);

    @Query("SELECT i FROM Identification i WHERE i.organization.id = :organizationId")
    List<Identification> findByOrganizationId(@Param("organizationId") Long organizationId);

    @Query("""
            SELECT COUNT(i) > 0
            FROM Identification i
            WHERE i.organization IS NOT NULL
              AND i.idType = :idType
              AND LOWER(i.idNumber) = LOWER(:idNumber)
            """)
    boolean existsByOrganizationIdNumber(@Param("idType") IdType idType, @Param("idNumber") String idNumber);

    @Query("""
            SELECT i
            FROM Identification i
            WHERE i.organization IS NOT NULL
              AND i.idType = :idType
              AND LOWER(i.idNumber) = LOWER(:idNumber)
            """)
    Optional<Identification> findByOrganizationIdNumber(@Param("idType") IdType idType, @Param("idNumber") String idNumber);
}
