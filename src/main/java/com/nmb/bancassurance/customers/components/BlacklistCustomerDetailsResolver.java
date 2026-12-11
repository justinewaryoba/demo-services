package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.Organization;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.customers.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType.*;


@Component
@RequiredArgsConstructor
public class BlacklistCustomerDetailsResolver {
    private final CustomerRepository customerRepository;
    private final GroupRepository groupRepository;
    private final OrganizationRepository organizationRepository;

    public Map<Long, BlacklistCustomerDetails> detailsByRequestId(Collection<CustomerBlacklistRequest> requests) {
        Map<Long, BlacklistCustomerDetails> customerDetails = customerDetailsById(requests);
        Map<Long, BlacklistCustomerDetails> groupDetails = groupDetailsById(requests);
        Map<Long, BlacklistCustomerDetails> organizationDetails = organizationDetailsById(requests);

        Map<Long, BlacklistCustomerDetails> detailsByRequestId = new HashMap<>();
        for (CustomerBlacklistRequest request : requests) {
            BlacklistCustomerDetails details = switch (request.getCustomerType()) {
                case GROUP -> groupDetails.get(request.getCustomerId());
                case ORGANIZATION -> organizationDetails.get(request.getCustomerId());
                case INDIVIDUAL, NON_INDIVIDUAL, FOREIGNER -> customerDetails.get(request.getCustomerId());
            };
            if (details != null) {
                detailsByRequestId.put(request.getId(), details);
            }
        }
        return detailsByRequestId;
    }

    private Map<Long, BlacklistCustomerDetails> customerDetailsById(Collection<CustomerBlacklistRequest> requests) {
        List<Long> customerIds = customerIdsOfType(requests, CUSTOMER_TYPES);
        return customerIds.isEmpty() ? Map.of() : customerRepository.findAllById(customerIds).stream()
         .collect(Collectors.toMap(Customer::getId, customer -> new BlacklistCustomerDetails(customer.getFullName(), customer.getUserNumber())));
    }

    private Map<Long, BlacklistCustomerDetails> groupDetailsById(Collection<CustomerBlacklistRequest> requests) {
        List<Long> groupIds = customerIdsOfType(requests, GROUP_TYPES);
        return groupIds.isEmpty() ? Map.of() : groupRepository.findAllById(groupIds).stream()
         .collect(Collectors.toMap(Group::getId, group -> new BlacklistCustomerDetails(group.getName(), group.getReference())));
    }

    private Map<Long, BlacklistCustomerDetails> organizationDetailsById(Collection<CustomerBlacklistRequest> requests) {
        List<Long> organizationIds = customerIdsOfType(requests, ORGANIZATION_TYPES);
        return organizationIds.isEmpty() ? Map.of() : organizationRepository.findAllById(organizationIds).stream()
         .collect(Collectors.toMap(Organization::getId, organization -> new BlacklistCustomerDetails(organization.getName(), organization.getReference())));
    }

    private List<Long> customerIdsOfType(Collection<CustomerBlacklistRequest> requests, Set<BlacklistCustomerType> customerTypes) {
        return requests.stream()
         .filter(request -> customerTypes.contains(request.getCustomerType()))
         .map(CustomerBlacklistRequest::getCustomerId)
         .distinct()
         .toList();
    }

    public record BlacklistCustomerDetails(String name, String reference) {
    }
}
