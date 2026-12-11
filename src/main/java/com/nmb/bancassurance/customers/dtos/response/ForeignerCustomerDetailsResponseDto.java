package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nmb.bancassurance.customers.dtos.CreatorDto;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.MaritalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForeignerCustomerDetailsResponseDto {
    private Long id;
    private String customerId;
    private CustomerStatus status;
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
    private ForeignerCustomerStatus foreignerStatus;
    @JsonProperty("isDeceased")
    private boolean deceased;
    private String fullName;
    private String dateOfBirth;
    private Gender gender;
    private MaritalStatus maritalStatus;
    private String nationality;
    private String physicalAddress;
    private String primaryPhone;
    private String emailAddress;
    private Identity identity;
    private String passportFileUrl;
    private String visaFileUrl;
    private String workPermitFileUrl;
    private String localContactName;
    private String localContactPhone;
    private String localSponsorDetailsFileUrl;
    private String durationOfStay;
    private String contactPersonName;
    private String clientTitle;
    private String occupation;
    private String contactPersonMobileNumber;
    private String createdAt;
    private CreatorDto createdBy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Identity {
        private IdType idType;
        private String idNumber;
    }
}
