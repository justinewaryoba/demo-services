package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.models.Customer;

import java.util.Optional;

public interface CustomerLookupService {
    Optional<Customer> findCustomerById(Long id);
    boolean existsById(Long id);
    Optional<Customer> findByPhoneNumber(String phoneNumber);
    Optional<Customer> findByCustomerIdNumber(String idNumber);
}
