package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.AddressType;
import com.nmb.bancassurance.customers.models.Address;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AddressRepository extends BaseRepository<Address> {
    @Query("""
            SELECT a FROM Address a
            LEFT JOIN a.ward w
            LEFT JOIN w.district d
            LEFT JOIN d.region r
            WHERE a.addressType = :addressType AND a.customer.id = :customerId
    """)
    Optional<Address> findByCustomerId(Long customerId, AddressType addressType);
}
