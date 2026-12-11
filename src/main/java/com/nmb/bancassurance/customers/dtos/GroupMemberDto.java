package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.GroupMember;
import com.nmb.bancassurance.customers.models.PhoneNumber;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.format.DateTimeFormatter;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupMemberDto {
    private Long id;
    private Gender gender;
    private String lastName;
    private String joinedAt;
    private String fullName;
    private String firstName;
    private String customerId;
    private String middleName;
    private String dateOfBirth;
    private String phoneNumber;
    private GroupMemberRole role;
    private boolean hasIncompleteKyc;
    private String status;
    private boolean eligibleForCover;
    private int age;

    private static final DateTimeFormatter JOINED_AT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static GroupMemberDto from(GroupMember member, String customerStatus, boolean eligibleForCover) {
        GroupMemberDto dto = from(member);
        dto.setStatus(customerStatus);
        dto.setEligibleForCover(eligibleForCover);
        return dto;
    }

    public static GroupMemberDto from(GroupMember groupMember) {
        Customer customer = groupMember.getCustomer();
        java.util.Date dob = customer.getDateOfBirth();

        return GroupMemberDto.builder()
                .id(customer.getId())
                .age(calculateAge(dob))
                .gender(customer.getGender())
                .lastName(customer.getLastName())
                .fullName(customer.getFullName())
                .firstName(customer.getFirstName())
                .middleName(customer.getMiddleName())
                .customerId(customer.getUserNumber())
                .hasIncompleteKyc(!customer.hasCompleteKyc())
                .dateOfBirth(dob != null ? DateFormatter.formatToDate(dob) : null)
                .phoneNumber(customer.getPhoneNumbers().stream().findFirst().map(PhoneNumber::getNumber).orElse(null))
                .role(groupMember.getRole())
                .joinedAt(groupMember.getJoinedAt() != null ? groupMember.getJoinedAt().format(JOINED_AT_FORMATTER) : null)
                .build();
    }

    private static int calculateAge(java.util.Date dateOfBirth) {
        if (dateOfBirth == null) return 0;
        return DateFormatter.calculateAgeFromDate(dateOfBirth);
    }
}
