package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nmb.bancassurance.customers.enumeration.EmploymentStatus;
import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerComprehensiveResponseDto {
    private List<AccountDto> accounts;
    private AdditionalInfoDto additionalInfo;
    private ContactInfoDto contactInfo;
    private EmploymentInfoDto employmentInfo;
    private GeneralInfoDto generalInfo;
    private List<IdentityDto> identities;
    private ResidentialAddressDto residentialAddress;
    private OrganisationInfoDto organizationInfo;

    @JsonProperty("isVATExempted")
    private boolean isVATExempted;

    private Long vatExemptionFileId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountDto {
        private Long id;
        private String accountHolderName;
        private String accountNumber;
        private String accountType;
        private String bankName;
        private String currency;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdditionalInfoDto {
        private String clientSubClass;
        private String disabilityStatus;
        private String placeOfBirth;
        private String relatedPartyAndRelationship;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactInfoDto {
        private String primaryEmail;
        private String primaryPhone;
        private String secondaryEmail;
        private String secondaryPhone;
        private String tertiaryEmail;
        private String tertiaryPhone;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmploymentInfoDto {
        private String employerContact;
        private String employerName;
        private String employmentDuration;
        private EmploymentStatus employmentStatus;
        private String occupation;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeneralInfoDto {
        private String clientTitle;
        private String dateOfBirth;
        private String firstName;
        private String gender;
        private String lastName;
        private String maritalStatus;
        private String middleName;
        private Location nationality;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IdentityDto {
        private String idNumber;
        private IdType idType;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResidentialAddressDto {
        private Location district;
        private String houseNumber;
        private String postalAddress;
        private Location region;
        private String street;
        private Location ward;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Location {
        private Long id;
        private String name;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrganisationInfoDto {
        private String organizationName;
        private String businessType;
        private CountryOfRegistrationDto countryOfRegistration;
        private String contactPersonPhone;
        private String contactPersonFullName;
        private String vrnNumber;
        private String registrationDate;
        private String registrationNumber;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CountryOfRegistrationDto {
        private Long id;
        private String name;
    }
}