package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.OrganizationMemberRole;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneId;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrganizationMemberRequestDto {
    @Positive(message = "Member customer id must be a positive number")
    private Long memberCustomerId;

    private OrganizationMemberRole role;

    private CustomerRequestDto customerRequestDto;
    private CustomerRequestDto.GeneralInfoDto generalInfo;
    private CustomerRequestDto.ContactInfoDto contactInfo;
    private java.util.List<CustomerRequestDto.Identity> identities;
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

    @AssertTrue(message = "customerRequestDto is required when memberCustomerId is null")
    public boolean hasValidResolutionPayload() {
        return memberCustomerId != null || resolveCustomerRequestDto() != null;
    }

    public CustomerRequestDto resolveCustomerRequestDto() {
        if (customerRequestDto != null) return customerRequestDto;
        if (generalInfo == null && contactInfo == null && (identities == null || identities.isEmpty())) {
            return resolveFromFlatPayload();
        }

        return CustomerRequestDto.builder()
                .generalInfo(generalInfo)
                .contactInfo(contactInfo)
                .identities(identities)
                .build();
    }

    private CustomerRequestDto resolveFromFlatPayload() {
        boolean hasFlat = firstName != null || middleName != null || lastName != null
                || gender != null || dateOfBirth != null || idType != null
                || idNumber != null || phoneNumber != null;
        if (!hasFlat) return null;

        CustomerRequestDto.GeneralInfoDto flatGeneralInfo = CustomerRequestDto.GeneralInfoDto.builder()
                .firstName(firstName)
                .middleName(middleName)
                .lastName(lastName)
                .gender(gender)
                .dateOfBirth(toLocalDate(dateOfBirth))
                .build();

        CustomerRequestDto.ContactInfoDto flatContactInfo = CustomerRequestDto.ContactInfoDto.builder()
                .primaryPhone(phoneNumber)
                .build();

        java.util.List<CustomerRequestDto.Identity> flatIdentities =
                (idType != null || idNumber != null)
                        ? java.util.List.of(CustomerRequestDto.Identity.builder().idType(idType).idNumber(idNumber).build())
                        : java.util.List.of();

        return CustomerRequestDto.builder()
                .generalInfo(flatGeneralInfo)
                .contactInfo(flatContactInfo)
                .identities(flatIdentities)
                .build();
    }

    private LocalDate toLocalDate(java.util.Date value) {
        return value != null
                ? value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                : null;
    }
}
