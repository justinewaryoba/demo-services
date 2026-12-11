package com.nmb.bancassurance.customers.services.implementors;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nmb.bancassurance.customers.components.CustomerRestrictionResolver;
import com.nmb.bancassurance.customers.components.GroupBaseComponent;
import com.nmb.bancassurance.customers.dtos.request.CreateGroupMemberDto;
import com.nmb.bancassurance.customers.dtos.request.GroupLifeOnboardingRequest;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import com.nmb.bancassurance.customers.enumeration.GroupStatus;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.exceptions.InvalidArgumentException;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.District;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.GroupMember;
import com.nmb.bancassurance.customers.repository.BranchRepository;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.DistrictRepository;
import com.nmb.bancassurance.customers.repository.GroupMemberRepository;
import com.nmb.bancassurance.customers.repository.GroupReferenceCounterRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GroupServiceImplGroupLifeOnboardingTest {

    private static final String GROUP_NAME = "Staff Welfare";

    private GroupServiceImpl groupService;
    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private PhoneNumberRepository phoneNumberRepository;
    private IdentificationRepository identificationRepository;
    private CustomerRepository customerRepository;
    private DistrictRepository districtRepository;
    private GroupReferenceCounterRepository groupReferenceCounterRepository;
    private CustomerRestrictionResolver restrictionResolver;

    @BeforeEach
    void setUp() {
        groupRepository = mock(GroupRepository.class);
        groupMemberRepository = mock(GroupMemberRepository.class);
        phoneNumberRepository = mock(PhoneNumberRepository.class);
        identificationRepository = mock(IdentificationRepository.class);
        customerRepository = mock(CustomerRepository.class);
        districtRepository = mock(DistrictRepository.class);
        groupReferenceCounterRepository = mock(GroupReferenceCounterRepository.class);
        restrictionResolver = mock(CustomerRestrictionResolver.class);
        BranchRepository branchRepository = mock(BranchRepository.class);

        GroupBaseComponent component = mock(GroupBaseComponent.class);
        when(component.getBaseServiceComponent()).thenReturn(new BaseServiceComponent(null));
        when(component.getGroupRepository()).thenReturn(groupRepository);
        when(component.getGroupMemberRepository()).thenReturn(groupMemberRepository);
        when(component.getPhoneNumberRepository()).thenReturn(phoneNumberRepository);
        when(component.getIdentificationRepository()).thenReturn(identificationRepository);
        when(component.getCustomerRepository()).thenReturn(customerRepository);
        when(component.getDistrictRepository()).thenReturn(districtRepository);
        when(component.getBranchRepository()).thenReturn(branchRepository);
        when(component.getGroupReferenceCounterRepository()).thenReturn(groupReferenceCounterRepository);
        when(component.getRestrictionResolver()).thenReturn(restrictionResolver);
        when(restrictionResolver.isEligibleForCover(any(Customer.class))).thenReturn(true);
        when(restrictionResolver.restrictionOf(any(Group.class))).thenReturn(Optional.empty());
        when(groupMemberRepository.save(any(GroupMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(groupRepository.save(any(Group.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        groupService = new GroupServiceImpl(component, null, null);
    }

    @Test
    void returnsAuthoritativeCustomerIdsForSubmittedReferences() {
        Group group = activeGroup();
        when(groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(GROUP_NAME))
                .thenReturn(Optional.of(group));
        when(groupRepository.save(group)).thenReturn(group);
        when(groupMemberRepository.findByGroupIdAndRole(700L, GroupMemberRole.CHAIRPERSON))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.findByGroupIdAndCustomerId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.countByGroupId(700L)).thenReturn(5L);

        Map<String, Customer> customersById = customersById();
        customersById.forEach((idNumber, customer) -> {
            String phone = customer.getUsername();
            when(phoneNumberRepository.findCustomerByNumber(phone)).thenReturn(Optional.of(customer));
            when(identificationRepository.findCustomerByIdNumber(idNumber)).thenReturn(Optional.of(customer));
        });

        var response = groupService.onboard(request(customersById));
        Map<String, Object> body = new ObjectMapper().convertValue(
                response.getBody(), new TypeReference<>() {});
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> people = (List<Map<String, Object>>) data.get("people");

        assertThat(data).containsEntry("groupId", 700L);
        assertThat(people)
                .extracting(person -> person.get("reference"))
                .containsExactly("LEADER", "MEMBER_1", "MEMBER_2", "MEMBER_3", "MEMBER_4");
        assertThat(people)
                .extracting(person -> person.get("customerId"))
                .containsExactly(1L, 2L, 3L, 4L, 5L);
    }

    @Test
    void rejectsDifferentSubmittedIdentitiesThatResolveToTheSameCustomer() {
        Group group = activeGroup();
        when(groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(GROUP_NAME))
                .thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndRole(700L, GroupMemberRole.CHAIRPERSON))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.findByGroupIdAndCustomerId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());

        Map<String, Customer> customersById = customersById();
        Customer duplicate = customersById.get("19900101000000000001");
        customersById.put("19900101000000000002", duplicate);
        customersById.forEach((idNumber, customer) -> {
            when(phoneNumberRepository.findCustomerByNumber(customer.getUsername()))
                    .thenReturn(Optional.of(customer));
            when(identificationRepository.findCustomerByIdNumber(idNumber))
                    .thenReturn(Optional.of(customer));
        });

        GroupLifeOnboardingRequest onboardingRequest = request(customersById);

        assertThatThrownBy(() -> groupService.onboard(onboardingRequest))
                .isInstanceOf(InvalidArgumentException.class)
                .hasMessageContaining("different customer");
    }

    @Test
    void createsMissingGroupCustomersAndMemberships() {
        when(groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(GROUP_NAME))
                .thenReturn(Optional.empty());
        when(groupReferenceCounterRepository.nextValueForYear(anyString())).thenReturn(1L);

        District district = new District();
        district.setId(2L);
        when(districtRepository.findById(2L)).thenReturn(Optional.of(district));
        when(groupRepository.saveAndFlush(any(Group.class))).thenAnswer(invocation -> {
            Group group = invocation.getArgument(0);
            group.setId(700L);
            return group;
        });

        AtomicLong customerId = new AtomicLong();
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setId(customerId.incrementAndGet());
            return customer;
        });
        when(groupMemberRepository.findByGroupIdAndRole(700L, GroupMemberRole.CHAIRPERSON))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.findByGroupIdAndCustomerId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.countByGroupId(700L)).thenReturn(5L);

        var response = groupService.onboard(request(customersById()));

        assertThat(response).isNotNull();
        verify(groupRepository).saveAndFlush(any(Group.class));
        verify(customerRepository, times(5)).save(any(Customer.class));
        verify(groupMemberRepository, times(5)).save(any(GroupMember.class));
    }

    @Test
    void replacesTheExistingChairpersonWhenTheSubmittedLeaderChanges() {
        Group group = activeGroup();
        Customer existingChair = Customer.builder().id(99L).build();
        GroupMember existingMembership = GroupMember.builder()
                .group(group)
                .customer(existingChair)
                .role(GroupMemberRole.CHAIRPERSON)
                .build();
        when(groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(GROUP_NAME))
                .thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndRole(700L, GroupMemberRole.CHAIRPERSON))
                .thenReturn(Optional.of(existingMembership));
        when(groupMemberRepository.findByGroupIdAndCustomerId(anyLong(), anyLong()))
                .thenReturn(Optional.empty());
        when(groupMemberRepository.countByGroupId(700L)).thenReturn(6L);
        Map<String, Customer> customersById = customersById();
        stubExistingCustomers(customersById);

        groupService.onboard(request(customersById));

        assertThat(existingMembership.getRole()).isEqualTo(GroupMemberRole.MEMBER);
        verify(groupMemberRepository).save(existingMembership);
    }

    @Test
    void rejectsRestrictedGroupBeforeChangingCustomersOrMemberships() {
        Group group = activeGroup();
        when(groupRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(GROUP_NAME))
                .thenReturn(Optional.of(group));
        when(restrictionResolver.restrictionOf(group)).thenReturn(Optional.of(CustomerStatus.BLACKLISTED));
        when(restrictionResolver.isEligibleForCover(CustomerStatus.BLACKLISTED)).thenReturn(false);
        GroupLifeOnboardingRequest onboardingRequest = request(customersById());

        assertThatThrownBy(() -> groupService.onboard(onboardingRequest))
                .isInstanceOf(InvalidArgumentException.class)
                .hasMessageContaining("group is not eligible for cover");
        verify(customerRepository, never()).save(any(Customer.class));
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    private Group activeGroup() {
        return Group.builder()
                .id(700L)
                .name(GROUP_NAME)
                .createdBy("sales")
                .status(GroupStatus.ACTIVE)
                .build();
    }

    private void stubExistingCustomers(Map<String, Customer> customersById) {
        customersById.forEach((idNumber, customer) -> {
            when(phoneNumberRepository.findCustomerByNumber(customer.getUsername()))
                    .thenReturn(Optional.of(customer));
            when(identificationRepository.findCustomerByIdNumber(idNumber))
                    .thenReturn(Optional.of(customer));
        });
    }

    private Map<String, Customer> customersById() {
        Map<String, Customer> customers = new LinkedHashMap<>();
        for (int index = 1; index <= 5; index++) {
            String idNumber = "1990010100000000000" + index;
            customers.put(idNumber, Customer.builder()
                    .id((long) index)
                    .username("25571000000" + index)
                    .firstName("Member")
                    .lastName("Number" + index)
                    .build());
        }
        return customers;
    }

    private GroupLifeOnboardingRequest request(Map<String, Customer> customersById) {
        int[] index = {0};
        List<GroupLifeOnboardingRequest.Person> people = customersById.entrySet().stream()
                .map(entry -> {
                    int personIndex = index[0]++;
                    return GroupLifeOnboardingRequest.Person.builder()
                            .reference(personIndex == 0 ? "LEADER" : "MEMBER_" + personIndex)
                            .role(personIndex == 0
                                    ? GroupMemberRole.CHAIRPERSON
                                    : GroupMemberRole.MEMBER)
                            .customer(member(entry.getKey(), entry.getValue().getUsername()))
                            .build();
                })
                .toList();
        return GroupLifeOnboardingRequest.builder()
                .group(GroupLifeOnboardingRequest.GroupDetails.builder()
                        .name(GROUP_NAME)
                        .districtId(2L)
                        .phoneNumber("255710000001")
                        .build())
                .people(people)
                .build();
    }

    private CreateGroupMemberDto member(String idNumber, String phoneNumber) {
        return CreateGroupMemberDto.builder()
                .firstName("Member")
                .lastName("Person")
                .gender(Gender.MALE)
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .idType(IdType.NATIONAL_ID)
                .idNumber(idNumber)
                .phoneNumber(phoneNumber)
                .build();
    }
}
