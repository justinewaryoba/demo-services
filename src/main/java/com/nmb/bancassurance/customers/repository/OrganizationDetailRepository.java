package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.OrganizationDetail;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationDetailRepository extends BaseRepository<OrganizationDetail> {
    @Query("SELECT o FROM OrganizationDetail o WHERE o.customer.id = :customerId")
    Optional<OrganizationDetail> findByCustomerId(Long customerId);

    @Query("SELECT o FROM OrganizationDetail o WHERE LOWER(o.vrnNumber) = LOWER(:vrnNumber)")
    Optional<OrganizationDetail> findByVrnNumberIgnoreCase(String vrnNumber);

    @Query("SELECT o FROM OrganizationDetail o WHERE LOWER(o.registrationNumber) = LOWER(:registrationNumber)")
    Optional<OrganizationDetail> findByRegistrationNumberIgnoreCase(String registrationNumber);

    @Query("""
        SELECT o FROM OrganizationDetail o
        WHERE LOWER(o.vrnNumber) = LOWER(:vrnNumber)
        AND o.customer.id != :excludeCustomerId
    """)
    Optional<OrganizationDetail> findByVrnNumberExcludingCustomer(@Param("vrnNumber") String vrnNumber, @Param("excludeCustomerId") Long excludeCustomerId);
}
