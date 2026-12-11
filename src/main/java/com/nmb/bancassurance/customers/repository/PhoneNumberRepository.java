package com.nmb.bancassurance.customers.repository;

import com.nmb.bancassurance.customers.enumeration.PhoneType;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.PhoneNumber;
import com.nmb.bancassurance.shared.repositories.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PhoneNumberRepository extends BaseRepository<PhoneNumber> {
    @Query("SELECT p FROM PhoneNumber p WHERE p.phoneType = :phoneType AND p.customer.id = :customerId ORDER BY p.id DESC LIMIT 1")
    Optional<PhoneNumber> findPrimaryPhoneByCustomerId(Long customerId, PhoneType phoneType);

    Optional<PhoneNumber> findByNumber(String number);

    @Query("SELECT p.customer FROM PhoneNumber p WHERE p.number = :number")
    Optional<Customer> findCustomerByNumber(@Param("number") String number);

    @Query("SELECT p FROM PhoneNumber p WHERE p.customer.id = :customerId ORDER BY p.id ASC")
    List<PhoneNumber> findByCustomerId(@Param("customerId") Long customerId);

    Optional<PhoneNumber> findByCustomerIdAndNumber(Long customerId, String number);
}
