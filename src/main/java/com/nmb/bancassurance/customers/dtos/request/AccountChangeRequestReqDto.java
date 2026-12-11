package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.customers.models.AccountChangeRequest;
import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountChangeRequestReqDto {
    @NotBlank(message = "Account name cannot be blank")
    @Size(min = 3, max = 100, message = "Account name must be between 3 and 30 characters")
    private String accountName;

    @NotBlank(message = "Account number cannot be blank")
    @Size(min = 5, max = 20, message = "Account number must be between 5 and 20 characters")
    private String accountNumber;

    @Size(min = 5, max = 255, message = "Account description cannot exceed 100 characters")
    private String accountDescription;

    @NotNull(message = "Valid Currency is required")
    private CurrencyType currency;

    @NotNull(message = "Valid Account nature is required")
    private AccountNature accountNature;

    public boolean nothingToUpdateToInsurerAccount(PartnerAccount partnerAccount) {
        return Objects.equals(currency, partnerAccount.getCurrency()) &&
                Objects.equals(accountName, partnerAccount.getAccountName()) &&
                Objects.equals(accountNumber, partnerAccount.getAccountNumber()) &&
                Objects.equals(accountNature, partnerAccount.getAccountNature()) &&
                Objects.equals(accountDescription, partnerAccount.getAccountDescription());
    }

    public boolean nothingToUpdateToNmbAccount(NmbAccount nmbAccount) {
        return Objects.equals(currency, nmbAccount.getCurrency()) &&
                Objects.equals(accountName, nmbAccount.getAccountName()) &&
                Objects.equals(accountNumber, nmbAccount.getAccountNumber()) &&
                Objects.equals(accountNature, nmbAccount.getAccountNature());
    }

    public AccountChangeRequest toModel() {
        return AccountChangeRequest.builder()
                .currency(this.currency)
                .accountName(this.accountName)
                .accountNumber(this.accountNumber)
                .accountNature(this.accountNature)
                .status(AccountChangeRequestStatus.PENDING)
                .accountDescription(this.accountDescription)
                .createdBy(AccessControlUtils.getCurrentUsername())
                .build();
    }
}
