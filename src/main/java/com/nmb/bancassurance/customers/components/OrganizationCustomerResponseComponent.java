package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.ContactPersonRepository;
import com.nmb.bancassurance.customers.repository.EmailAddressRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.OrganizationDetailRepository;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.customers.services.AccountService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class OrganizationCustomerResponseComponent {
    private final AccountService accountService;
    private final PhoneNumberRepository phoneNumberRepository;
    private final EmailAddressRepository emailAddressRepository;
    private final IdentificationRepository identificationRepository;
    private final OrganizationDetailRepository organizationDetailRepository;
    private final ContactPersonRepository contactPersonRepository;
}

