package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class OrganizationBaseComponent {
    private final CustomerService customerService;
    private final CustomerRestrictionResolver restrictionResolver;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final OrganizationReferenceCounterRepository organizationReferenceCounterRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final IdentificationRepository identificationRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final WardRepository wardRepository;
    private final NationalityRepository nationalityRepository;
    private final BaseServiceComponent baseServiceComponent;
}
