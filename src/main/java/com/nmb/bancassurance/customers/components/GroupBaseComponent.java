package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.*;
import com.nmb.bancassurance.customers.services.CustomerService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class GroupBaseComponent {
    private final CustomerService customerService;
    private final NmbAccountDetailsService nmbAccountDetailsService;
    private final GroupRepository groupRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final AccountRepository accountRepository;
    private final BranchRepository branchRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;
    private final CustomerRepository customerRepository;
    private final MediaServiceClient mediaServiceClient;
    private final ApplicationEventPublisher eventPublisher;
    private final BaseServiceComponent baseServiceComponent;
    private final GroupMemberRepository groupMemberRepository;
    private final PhoneNumberRepository phoneNumberRepository;
    private final IdentificationRepository identificationRepository;
    private final GroupReferenceCounterRepository groupReferenceCounterRepository;
}
