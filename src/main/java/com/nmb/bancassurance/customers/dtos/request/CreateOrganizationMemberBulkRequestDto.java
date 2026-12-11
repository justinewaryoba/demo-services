package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberRole;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrganizationMemberBulkRequestDto {
    @Valid
    private List<CreateOrganizationMemberRequestDto> members;

    // Backward-compatible root-level single member payload support
    private Long memberCustomerId;
    private OrganizationMemberRole role;
    private CustomerRequestDto customerRequestDto;
    private CustomerRequestDto.GeneralInfoDto generalInfo;
    private CustomerRequestDto.ContactInfoDto contactInfo;
    private List<CustomerRequestDto.Identity> identities;
    private String firstName;
    private String middleName;
    private String lastName;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @JsonDeserialize(using = FlexibleDateDeserializer.class)
    private java.util.Date dateOfBirth;
    private Gender gender;
    private String idNumber;
    private IdType idType;
    private String phoneNumber;

    @AssertTrue(message = "Members payload is required")
    public boolean hasMembersPayload() {
        return !resolveMembers().isEmpty();
    }

    public List<CreateOrganizationMemberRequestDto> resolveMembers() {
        if (members != null && !members.isEmpty()) {
            return members;
        }
        if (!hasSingleMemberFields()) {
            return List.of();
        }

        CreateOrganizationMemberRequestDto single = CreateOrganizationMemberRequestDto.builder()
                .memberCustomerId(memberCustomerId)
                .role(role)
                .customerRequestDto(customerRequestDto)
                .generalInfo(generalInfo)
                .contactInfo(contactInfo)
                .identities(identities)
                .firstName(firstName)
                .middleName(middleName)
                .lastName(lastName)
                .dateOfBirth(dateOfBirth)
                .gender(gender)
                .idNumber(idNumber)
                .idType(idType)
                .phoneNumber(phoneNumber)
                .build();
        return List.of(single);
    }

    private boolean hasSingleMemberFields() {
        return StreamCompat.anyNotNull(
                memberCustomerId, role, customerRequestDto, generalInfo, contactInfo, identities,
                firstName, middleName, lastName, dateOfBirth, gender, idNumber, idType, phoneNumber
        );
    }

    private static class StreamCompat {
        static boolean anyNotNull(Object... values) {
            for (Object value : values) {
                if (value != null) {
                    if (value instanceof String s) {
                        if (!s.isBlank()) return true;
                    } else {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
