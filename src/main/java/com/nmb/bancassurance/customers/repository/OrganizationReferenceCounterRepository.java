package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.OrganizationReferenceCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganizationReferenceCounterRepository extends JpaRepository<OrganizationReferenceCounter, Long> {
    @Query(value = """
            INSERT INTO organization_reference_counters(id, reference_year, last_value)
            VALUES (nextval('organization_reference_counters_seq'), :referenceYear, 1)
            ON CONFLICT (reference_year)
            DO UPDATE SET last_value = organization_reference_counters.last_value + 1
            RETURNING last_value
            """, nativeQuery = true)
    Long nextValueForYear(@Param("referenceYear") String referenceYear);
}
