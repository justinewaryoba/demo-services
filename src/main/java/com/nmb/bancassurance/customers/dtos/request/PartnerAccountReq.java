package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.customers.models.NmbAccount;
import com.nmb.bancassurance.customers.models.PartnerAccount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerAccountReq {

    @NotBlank(message = "Account name cannot be blank")
    @Size(min = 3, max = 100, message = "Account name must be between 3 and 100 characters")
    private String accountName;

    @NotNull(message = "Account nature cannot be blank")
    @ValidEnum(enumClass = AccountNature.class, message = "Invalid account nature")
    private AccountNature accountNature;

    @NotNull(message = "Currency type cannot be null")
    @ValidEnum(enumClass = CurrencyType.class, message = "Invalid currency type")
    private CurrencyType currency;

    @NotBlank(message = "Account number cannot be blank")
    @Size(min = 10, max = 20, message = "Account number must be between 6 and 20 characters")
    private String accountNumber;

    public PartnerAccount toPartnerAccount() {
        return PartnerAccount.builder()
                .currency(currency)
                .accountNature(accountNature)
                .accountName(accountName)
                .accountNumber(accountNumber)
                .status(AccountStatus.PENDING)
                .build();
    }

    public NmbAccount toNmbAccount() {
        return NmbAccount.builder()
                .currency(currency)
                .accountNature(accountNature)
                .accountName(accountName)
                .accountNumber(accountNumber)
                .status(AccountStatus.ACTIVE)
                .build();
    }
}
