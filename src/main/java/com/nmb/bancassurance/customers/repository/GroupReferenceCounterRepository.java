package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.GroupReferenceCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface GroupReferenceCounterRepository extends JpaRepository<GroupReferenceCounter, Long> {

    @Query(value = """
            INSERT INTO group_reference_counters(id, reference_year, last_value)
            VALUES (nextval('group_reference_counters_seq'), :referenceYear, 1)
            ON CONFLICT (reference_year)
            DO UPDATE SET last_value = group_reference_counters.last_value + 1
            RETURNING last_value
            """, nativeQuery = true)
    Long nextValueForYear(@Param("referenceYear") String referenceYear);
}
