package com.nmb.bancassurance.customers.components;

import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationDto;
import com.nmb.bancassurance.customers.dtos.organization.OrganizationListItemDto;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.Organization;
import com.nmb.bancassurance.customers.repository.CustomerBlacklistRequestRepository;
import com.nmb.bancassurance.customers.repository.CustomerDeceasedStatusRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType.CUSTOMER_TYPES;
import static com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType.GROUP_TYPES;
import static com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType.ORGANIZATION_TYPES;

@Component
@RequiredArgsConstructor
public class CustomerRestrictionResolver {

    private final CustomerBlacklistRequestRepository blacklistRequestRepository;
    private final CustomerDeceasedStatusRequestRepository deceasedRequestRepository;

    public boolean isEligibleForCover(Customer customer) {
        return isEligibleForCover(displayedStatusOf(customer));
    }

    public boolean isEligibleForCover(CustomerStatus status) {
        return status == null || !status.isCoverRestriction();
    }

    public boolean isEligibleForCover(CustomerStatus status, Customer customer) {
        return customer != null && !customer.isDeceased() && isEligibleForCover(status);
    }

    public Optional<CustomerStatus> restrictionOf(Customer customer) {
        return restrictionFrom(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(customer.getId(), CUSTOMER_TYPES));
    }

    public Optional<CustomerStatus> restrictionOf(Group group) {
        return restrictionFrom(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(group.getId(), GROUP_TYPES));
    }

    public Optional<CustomerStatus> restrictionOf(Organization organisation) {
        return restrictionFrom(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(organisation.getId(), ORGANIZATION_TYPES));
    }

    public Optional<CustomerStatus> restrictionOf(Long customerId, BlacklistCustomerType customerType) {
        return restrictionFrom(blacklistRequestRepository.findFirstByCustomerIdAndCustomerTypeInAndDeletedAtIsNullOrderByIdDesc(customerId, customerType.typeGroup()));
    }

    public GroupDto withCoverEligibility(GroupDto groupDto, Group group) {
        return withCoverEligibility(groupDto, restrictionOf(group).orElse(null));
    }

    public OrganizationDto withCoverEligibility(OrganizationDto organizationDto, Organization organisation) {
        return withCoverEligibility(organizationDto, restrictionOf(organisation).orElse(null));
    }

    public GroupDto withCoverEligibility(GroupDto groupDto, CustomerStatus restriction) {
        return groupDto.toBuilder()
         .status(displayedGroupStatus(groupDto.getStatus(), restriction))
         .coverRestriction(restriction)
         .eligibleForCover(isEligibleForCover(restriction))
         .build();
    }

    public OrganizationDto withCoverEligibility(OrganizationDto organizationDto, CustomerStatus restriction) {
        return organizationDto.toBuilder()
         .status(displayedOrganizationStatus(organizationDto.getStatus(), restriction))
         .coverRestriction(restriction)
         .eligibleForCover(isEligibleForCover(restriction))
         .build();
    }

    public OrganizationListItemDto withCoverEligibility(OrganizationListItemDto organizationListItemDto, CustomerStatus restriction) {
        return organizationListItemDto.toBuilder()
         .status(displayedOrganizationStatus(organizationListItemDto.getStatus(), restriction))
         .coverRestriction(restriction)
         .eligibleForCover(isEligibleForCover(restriction))
         .build();
    }

    public String customerStatusNameOf(Customer customer) {
        CustomerStatus status = displayedStatusOf(customer);
        return status == null ? null : status.name();
    }

    public CustomerStatus displayedStatusOf(Customer customer) {
        CustomerStatus restriction = restrictionOf(customer).orElse(null);
        return displayedStatusOf(customer, restriction);
    }

    public String customerStatusNameOf(Customer customer, CustomerStatus restriction) {
        CustomerStatus status = displayedStatusOf(customer, restriction);
        return status == null ? null : status.name();
    }

    public CustomerStatus displayedStatusOf(Customer customer, CustomerStatus restriction) {
        return displayedCustomerStatus(customer, restriction, kycAdjustedStatusOf(customer), hasPendingDeceasedMark(customer));
    }

    private CustomerStatus displayedCustomerStatus(Customer customer, CustomerStatus restriction, CustomerStatus baseStatus, boolean pendingDeceasedMark) {
        if (customer != null && customer.isDeceased()) {
            return CustomerStatus.DECEASED;
        }
        if (restriction != null) {
            return restriction;
        }
        if (pendingDeceasedMark) {
            return CustomerStatus.PENDING_DECEASED;
        }
        return baseStatus;
    }

    private boolean hasPendingDeceasedMark(Customer customer) {
        return customer != null && customer.getId() != null
         && deceasedRequestRepository.existsByCustomerIdAndActionAndStatusInAndDeletedAtIsNull(
         customer.getId(), DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES);
    }

    private Map<Long, CustomerStatus> restrictionsByCustomerId(Collection<Customer> customers) {
        List<Long> customerIds = customers.stream().map(Customer::getId).filter(Objects::nonNull).toList();
        return customerIds.isEmpty() ? Map.of() : restrictionsById(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(customerIds, CUSTOMER_TYPES));
    }

    public Map<Long, CustomerStatus> customerListStatusesByCustomerId(Collection<Customer> customers) {
        return statusesByCustomerId(customers, this::listStatusOf);
    }

    public Map<Long, CustomerStatus> customerMemberStatusesByCustomerId(Collection<Customer> customers) {
        return statusesByCustomerId(customers, this::kycAdjustedStatusOf);
    }

    public String customerStatusNameFrom(Map<Long, CustomerStatus> statuses, Customer customer) {
        if (customer == null || customer.getId() == null) {
            return null;
        }
        CustomerStatus status = statuses.get(customer.getId());
        return status == null ? null : status.name();
    }

    public boolean isEligibleForCover(Map<Long, CustomerStatus> statuses, Customer customer) {
        if (customer == null || customer.getId() == null) {
            return false;
        }
        return isEligibleForCover(statuses.get(customer.getId()), customer);
    }

    private Map<Long, CustomerStatus> statusesByCustomerId(Collection<Customer> customers,
                                                           Function<Customer, CustomerStatus> displayedStatus) {
        Map<Long, CustomerStatus> restrictions = restrictionsByCustomerId(customers);
        Set<Long> pendingDeceasedMarks = pendingDeceasedMarkCustomerIds(customers);
        Map<Long, CustomerStatus> statuses = new HashMap<>();
        for (Customer customer : customers) {
            if (customer.getId() != null) {
                CustomerStatus restriction = restrictions.get(customer.getId());
                statuses.put(customer.getId(), displayedCustomerStatus(customer, restriction, displayedStatus.apply(customer), pendingDeceasedMarks.contains(customer.getId())));
            }
        }
        return statuses;
    }

    private Set<Long> pendingDeceasedMarkCustomerIds(Collection<Customer> customers) {
        List<Long> customerIds = customers.stream().map(Customer::getId).filter(Objects::nonNull).toList();
        return customerIds.isEmpty() ? Set.of() : new HashSet<>(deceasedRequestRepository.findCustomerIdsWithRequest(
         customerIds, DeceasedStatusAction.MARK_DECEASED, DeceasedStatusRequestStatus.OPEN_STATUSES));
    }

    public Map<Long, CustomerStatus> restrictionsByGroupId(Collection<Group> groups) {
        List<Long> groupIds = groups.stream().map(Group::getId).filter(Objects::nonNull).toList();
        return groupIds.isEmpty() ? Map.of() : restrictionsById(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(groupIds, GROUP_TYPES));
    }

    public Map<Long, CustomerStatus> restrictionsByOrganisationId(Collection<Organization> organisations) {
        List<Long> organisationIds = organisations.stream().map(Organization::getId).filter(Objects::nonNull).toList();
        return organisationIds.isEmpty() ? Map.of() : restrictionsById(blacklistRequestRepository.findLatestRequestsByCustomerIdsAndTypes(organisationIds, ORGANIZATION_TYPES));
    }

    private Map<Long, CustomerStatus> restrictionsById(List<CustomerBlacklistRequest> latestRequests) {
        return latestRequests.stream()
         .filter(request -> request.resultingRestriction().isPresent())
         .collect(Collectors.toMap(
          CustomerBlacklistRequest::getCustomerId,
          request -> request.resultingRestriction().orElseThrow(),
          (first, second) -> first));
    }

    private Optional<CustomerStatus> restrictionFrom(Optional<CustomerBlacklistRequest> latestRequest) {
        return latestRequest.flatMap(CustomerBlacklistRequest::resultingRestriction);
    }

    private CustomerStatus listStatusOf(Customer customer) {
        if (customer == null) {
            return null;
        }
        if (ClientType.NON_INDIVIDUAL.equals(customer.getClientType())) {
            return CustomerStatus.ACTIVE;
        }
        return kycAdjustedStatusOf(customer);
    }

    private CustomerStatus kycAdjustedStatusOf(Customer customer) {
        if (customer == null) {
            return null;
        }
        if (CustomerStatus.ACTIVE.equals(customer.getStatus()) && !customer.hasCompleteKyc()) {
            return CustomerStatus.PENDING;
        }
        return customer.getStatus();
    }

    private GroupStatus displayedGroupStatus(GroupStatus storedStatus, CustomerStatus restriction) {
        if (restriction == null) {
            return storedStatus;
        }
        return switch (restriction) {
            case PENDING_BLACKLIST -> GroupStatus.PENDING_BLACKLIST;
            case BLACKLISTED -> GroupStatus.BLACKLISTED;
            case PENDING_WHITELIST -> GroupStatus.PENDING_WHITELIST;
            default -> storedStatus;
        };
    }

    private OrganizationStatus displayedOrganizationStatus(OrganizationStatus storedStatus, CustomerStatus restriction) {
        if (restriction == null) {
            return storedStatus;
        }
        return switch (restriction) {
            case PENDING_BLACKLIST -> OrganizationStatus.PENDING_BLACKLIST;
            case BLACKLISTED -> OrganizationStatus.BLACKLISTED;
            case PENDING_WHITELIST -> OrganizationStatus.PENDING_WHITELIST;
            default -> storedStatus;
        };
    }
}
