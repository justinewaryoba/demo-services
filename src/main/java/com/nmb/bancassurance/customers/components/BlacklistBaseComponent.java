package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.repository.CustomerBlacklistRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerBlacklistRevisionRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.customers.repository.OrganizationRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Getter
@Component
@RequiredArgsConstructor
public class BlacklistBaseComponent {
    private final CustomerRepository customerRepository;
    private final CustomerBlacklistRequestRepository blacklistRequestRepository;
    private final CustomerBlacklistRevisionRepository blacklistRevisionRepository;
    private final CustomerRestrictionResolver restrictionResolver;
    private final BlacklistCustomerDetailsResolver customerDetailsResolver;
    private final GroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;
    private final BaseServiceComponent baseServiceComponent;
    private final MediaServiceClient mediaServiceClient;
    private final ApplicationEventPublisher eventPublisher;
}
