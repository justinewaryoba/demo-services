package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.EmailAddressRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.OrganizationMemberRepository;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.repository.AddressRepository;
import com.nmb.bancassurance.customers.repository.EmploymentInfoRepository;
import com.nmb.bancassurance.customers.repository.NationalityRepository;
import com.nmb.bancassurance.customers.repository.WardRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class OrganizationMemberComponent {
    private final BaseServiceComponent baseServiceComponent;
    private final CustomerRepository customerRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final IdentificationRepository identificationRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final EmailAddressRepository emailAddressRepository;
    private final AccountRepository accountRepository;
    private final AddressRepository addressRepository;
    private final EmploymentInfoRepository employmentInfoRepository;
    private final NationalityRepository nationalityRepository;
    private final WardRepository wardRepository;
}
