package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.dtos.*;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.EmploymentStatus;
import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CustomerResponseDto extends CustomerDTO {
    private boolean eligibleForCover;
    private CustomerStatus coverRestriction;
    private String imageUrl;
    private String lastEngagementDate;
    private String createdAt;
    private String maritalStatus;
    private String gender;
    private Long tin;
    private Long vrn;
    private Integer ageNextBirthday;
    private List<AccountDto> accounts;
    private ContactDto contacts;
    private CreatorDto createdBy;
    private List<IdentificationDto> identities;
    private List<PhoneNumberDto> phoneNumbers;
    private String occupation;
    private String employerName;
    private String employmentDuration;
    private String employerContact;
    private EmploymentStatus employmentStatus;
    private String fullName;
    private String primaryEmail;
    private IdType idType;
    private String idNumber;
    private String accountNumber;
    private String placeOfBirth;
    private String primaryPhone;
    private Long memberCount;
    private boolean hasIncompleteKyc;
    private boolean isVATExempted;
}
