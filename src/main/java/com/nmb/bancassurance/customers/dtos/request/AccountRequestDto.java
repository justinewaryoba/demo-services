package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.models.Organization;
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
public class AccountRequestDto {
    private Long id = null;
    
    @NotNull(message = "Currency type cannot be null")
    @ValidEnum(enumClass = CurrencyType.class, message = "Invalid currency type")
    private CurrencyType currency;

    @NotBlank(message = "Account number cannot be blank")
    @Size(min = 5, max = 20, message = "Account number must be between 5 and 20 characters")
    private String accountNumber;

    @Size(min = 3, max = 15, message = "Bank name must be between 3 and 15 characters")
    private String bankName;

    @Size(min = 2, max = 25, message = "Account class must be between 3 and 15 characters")
    private String accountClass;

    private String accountHolderName;

    @NotNull(message = "Provide valid account type")
    @ValidEnum(enumClass = AccountType.class, message = "Invalid account type")
    private AccountType accountType;

    public Account toAccount(Customer customer) {
        return Account.builder()
                .bankName(bankName)
                .customer(customer)
                .currencyType(currency)
                .accountType(accountType)
                .isVerified(Boolean.FALSE)
                .accountClass(accountClass)
                .accountNumber(accountNumber)
                .accountHolderName(accountHolderName == null ? customer.getFullName() : accountHolderName)
                .build();
    }

    public Account toGroupAccount(Group group) {
        boolean blankHolderName = accountHolderName == null || accountHolderName.isBlank();
        return Account.builder()
                .group(group)
                .bankName(bankName == null ? "NMB BANK" : bankName)
                .currencyType(currency == null ? CurrencyType.TZS : currency)
                .accountType(accountType == null ? AccountType.JOINT : accountType)
                .isVerified(Boolean.FALSE)
                .accountClass(accountClass)
                .accountNumber(accountNumber)
                .accountHolderName(blankHolderName ? group.getName() : accountHolderName)
                .build();
    }

    public Account toOrganizationAccount(Organization organization) {
        boolean blankHolderName = accountHolderName == null || accountHolderName.isBlank();
        return Account.builder()
                .organization(organization)
                .bankName(bankName == null ? "NMB BANK" : bankName)
                .currencyType(currency == null ? CurrencyType.TZS : currency)
                .accountType(accountType == null ? AccountType.JOINT : accountType)
                .isVerified(Boolean.FALSE)
                .accountClass(accountClass)
                .accountNumber(accountNumber)
                .accountHolderName(blankHolderName ? organization.getName() : accountHolderName)
                .build();
    }
}
