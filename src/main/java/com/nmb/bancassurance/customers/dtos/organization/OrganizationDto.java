package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.OrganizationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationDto {
    private Long id;
    private String organizationName;
    private String registrationNumber;
    private String reference;
    private String businessType;
    private CountryOfRegistrationDto countryOfRegistration;
    private String vrnNumber;
    private String registrationDate;
    private OrganizationStatus status;
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
    private String createdBy;
    private String updatedBy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CountryOfRegistrationDto {
        private Long id;
        private String name;
        private String code;
    }
}
