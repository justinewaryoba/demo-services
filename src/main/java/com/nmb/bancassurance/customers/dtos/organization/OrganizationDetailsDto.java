package com.nmb.bancassurance.customers.dtos.organization;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationDetailsDto {
    @JsonUnwrapped
    private OrganizationDto organization;
    private Long memberCount;
    private ContactInfoDto contactInfo;
    private ResidentialAddressDto residentialAddress;
    private ContactPersonDto contactPerson;
    private java.util.List<OrganizationIdentificationDto> identifications;
    private java.util.List<OrganizationAccountDto> accounts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactInfoDto {
        private String primaryEmail;
        private String primaryPhone;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResidentialAddressDto {
        private LocationDto region;
        private LocationDto district;
        private LocationDto ward;
        private String street;
        private String houseNumber;
        private String postalAddress;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactPersonDto {
        private String fullName;
        private String phone;
        private String email;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LocationDto {
        private Long id;
        private String name;
        private String tiraCode;
    }
}
