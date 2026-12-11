package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.nmb.bancassurance.customers.dtos.request.CreateOrganizationMemberRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CustomerRequestDto;
import com.nmb.bancassurance.customers.dtos.request.NonIndividualCustomerRequestDto;
import com.nmb.bancassurance.customers.exceptions.NonIndividualValidation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NonIndividualDto {
    @Valid
    @NotNull(message = "Customer payload is required", groups = NonIndividualValidation.class)
    @JsonUnwrapped
    private NonIndividualCustomerRequestDto request;

    @Valid
    @NotNull(message = "Organization information is required", groups = NonIndividualValidation.class)
    private OrganizationDto organizationInfo;

    @Valid
    private List<CreateOrganizationMemberRequestDto> staffMembers;

    public CustomerRequestDto getCustomerRequestDto() {
        return request != null ? request.toCustomerRequestDto() : null;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrganizationDto {
        @Valid
        @NotNull(message = "Organization name is required")
        private String organizationName;

        @Valid
        @NotNull(message = "Business type is required")
        private String businessType;

        @Valid
        @NotNull(message = "Country of registration is required")
        private Long countryOfRegistration;

        @Valid
        @NotNull(message = "Contact phone number is required")
        private String contactPersonPhone;

        @Valid
        @NotNull(message = "Contact person name is required")
        private String contactPersonFullName;

        @Valid
        @NotNull(message = "VRN number is required")
        private String vrnNumber;

        @Valid
        @NotNull(message = "Contact person name is required")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        private Date registrationDate;

        @Valid
        @NotNull(message = "Registration number is required")
        private String registrationNumber;
    }
}
