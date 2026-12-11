package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.models.ForeignerCustomerMapping;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ForeignerCustomerMappingRepository extends BaseRepository<ForeignerCustomerMapping> {
    @Query("SELECT f FROM ForeignerCustomerMapping f WHERE f.customer.id = :customerId")
    Optional<ForeignerCustomerMapping> findByCustomerId(@Param("customerId") Long customerId);

    @Query("SELECT f FROM ForeignerCustomerMapping f WHERE f.customer.id IN :customerIds")
    List<ForeignerCustomerMapping> findByCustomerIdIn(@Param("customerIds") Collection<Long> customerIds);
}
