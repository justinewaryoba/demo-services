package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nmb.bancassurance.customers.enumeration.ClientType;
import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.ExistsBy;
import com.nmb.bancassurance.customers.enumeration.Language;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class CustomerDTO {
    private Long id;
    private CustomerStatus status;
    private String fullName;
    private String firstName;
    private String middleName;
    private String lastName;
    private String organizationName;
    private String occupation;
    private String nationality;
    private Long totalPolicies;
    private String customerId;
    private String updatedBy;
    private String updatedAt;
    private ClientType clientType;
    private String gender;
    private String dateOfBirth;
    private String accountNumber;
    private String imageUrl;
    @JsonProperty("isVATExempted")
    private boolean isVATExempted;
    private String primaryPhone;
    @JsonProperty("isBancassuranceCustomer")
    private boolean isBancassuranceCustomer;
    private Language language;
    private ExistsBy existsBy;
    private boolean hasIncompleteKyc;
    @JsonProperty("isDeceased")
    private boolean deceased;
}
