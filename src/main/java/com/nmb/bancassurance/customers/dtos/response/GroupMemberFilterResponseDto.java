package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.models.GroupMember;
import com.nmb.bancassurance.customers.models.Identification;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupMemberFilterResponseDto {

    private Long id;
    private String firstName;
    private String lastName;
    private Gender gender;
    private String dateOfBirth;
    private IdType idType;
    private String idNumber;
    private GroupMemberRole role;
    private boolean eligibleForCover;

    public static GroupMemberFilterResponseDto from(GroupMember groupMember, boolean eligibleForCover) {
        GroupMemberFilterResponseDto dto = from(groupMember);
        dto.setEligibleForCover(eligibleForCover);
        return dto;
    }

    public static GroupMemberFilterResponseDto from(GroupMember groupMember) {
        var customer = groupMember.getCustomer();
        Date dob = customer.getDateOfBirth();

        Identification identification = customer.getIdentifications() != null
                ? customer.getIdentifications().stream().findFirst().orElse(null)
                : null;

        return GroupMemberFilterResponseDto.builder()
                .id(customer.getId())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .gender(customer.getGender())
                .dateOfBirth(dob != null ? DateFormatter.formatToDate(dob) : null)
                .idType(identification != null ? identification.getIdType() : null)
                .idNumber(identification != null ? identification.getIdNumber() : null)
                .role(groupMember.getRole())
                .build();
    }
}
