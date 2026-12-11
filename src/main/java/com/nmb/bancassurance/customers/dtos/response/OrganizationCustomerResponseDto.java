package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.CreatorDto;
import com.nmb.bancassurance.customers.dtos.IdentificationDto;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrganizationCustomerResponseDto {
    private Long id;
    private String customerId;
    private CustomerStatus status;
    private ClientType clientType;
    private String organizationName;
    private String primaryPhone;
    private String primaryEmail;
    private List<AccountDto> accounts;
    private List<IdentificationDto> identities;
    private OrganizationInfoDto organizationInfo;
    private ContactPersonInfoDto contactPerson;
    private CreatorDto createdBy;
    private String updatedBy;
    private String createdAt;
    private String updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrganizationInfoDto {
        private String businessType;
        private String vrnNumber;
        private String registrationNumber;
        private String registrationDate;
        private String countryOfRegistration;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactPersonInfoDto {
        private String fullName;
        private String phone;
        private String email;
    }
}

