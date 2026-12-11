package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.AccountService;
import com.nmb.bancassurance.customers.services.LocationService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class CustomerBaseComponent {
    private final GatewayXClient gatewayXClient;
    private final AccountService accountService;
    private final LocationService locationService;
    private final BranchRepository branchRepository;
    private final AIGovIDExtractor aiGovIDExtractor;
    private final AddressRepository addressRepository;
    private final RelativeRepository relativeRepository;
    private final MediaServiceClient mediaServiceClient;
    private final CustomerRepository customerRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final BaseServiceComponent baseServiceComponent;
    private final PaymentServiceClient paymentServiceClient;
    private final GroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final NationalityRepository nationalityRepository;
    private final EmailAddressRepository emailAddressRepository;
    private final RelationshipRepository relationshipRepository;
    private final IdentificationRepository identificationRepository;
    private final NmbAccountDetailsService nmbAccountDetailsService;
    private final EmploymentInfoRepository employmentInfoRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final CustomerDocumentRepository customerDocumentRepository;
    private final ForeignerCustomerMappingRepository foreignerCustomerMappingRepository;
}
