package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.Language;
import com.nmb.bancassurance.customers.exceptions.NonIndividualValidation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NonIndividualCustomerRequestDto {
    @Valid
    private CustomerRequestDto.GeneralInfoDto generalInfo;

    @Valid
    private CustomerRequestDto.AdditionalInfoDto additionalInfo;

    @Valid
    private CustomerRequestDto.ResidentialAddressDto residentialAddress;

    @Valid
    @NotNull(message = "Contact information is required", groups = NonIndividualValidation.class)
    private CustomerRequestDto.ContactInfoDto contactInfo;

    @Valid
    @NotNull(message = "Accounts key is required", groups = NonIndividualValidation.class)
    @NotEmpty(message = "At least one account is required", groups = NonIndividualValidation.class)
    private List<AccountRequestDto> accounts;

    @Valid
    @NotEmpty(message = "At least one identity is required")
    private List<CustomerRequestDto.Identity> identities;

    @Positive(message = "Provide valid file ID")
    private Long fileId;

    @Positive(message = "Provide valid vat exemption file ID")
    private Long vatExemptionFileId;

    @Positive(message = "Provide valid profile image ID")
    private Long profileImageId;

    @Size(min = 2, max = 4, message = "Branch code must be between 2 and 4 characters")
    private String branchCode;

    private Language language;

    public CustomerRequestDto toCustomerRequestDto() {
        return CustomerRequestDto.builder()
                .generalInfo(generalInfo)
                .additionalInfo(additionalInfo)
                .residentialAddress(residentialAddress)
                .contactInfo(contactInfo)
                .accounts(accounts)
                .identities(identities)
                .fileId(fileId)
                .vatExemptionFileId(vatExemptionFileId)
                .profileImageId(profileImageId)
                .branchCode(branchCode)
                .language(language)
                .build();
    }
}
