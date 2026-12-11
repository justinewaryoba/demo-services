package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.customers.services.CustomerLookupService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CustomerLookupServiceImpl implements CustomerLookupService {
    private final CustomerRepository customerRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final IdentificationRepository identificationRepository;

    public CustomerLookupServiceImpl(CustomerRepository customerRepository,
                                     PhoneNumberRepository phoneNumberRepository,
                                     IdentificationRepository identificationRepository) {
        this.customerRepository = customerRepository;
        this.phoneNumberRepository = phoneNumberRepository;
        this.identificationRepository = identificationRepository;
    }

    @Override
    public Optional<Customer> findCustomerById(Long id) {
        return customerRepository.findById(id);
    }

    @Override
    public boolean existsById(Long id) {
        return customerRepository.existsById(id);
    }

    @Override
    public Optional<Customer> findByPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) return Optional.empty();
        return phoneNumberRepository.findByNumber(phoneNumber).map(p -> p.getCustomer());
    }

    @Override
    public Optional<Customer> findByCustomerIdNumber(String idNumber) {
        if (idNumber == null || idNumber.isBlank()) return Optional.empty();
        return identificationRepository.findByCustomerIdNumber(idNumber).map(i -> i.getCustomer());
    }
}
