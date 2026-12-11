package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationAccountDto {
    private CurrencyType currency;
    private String accountNumber;
    private String bankName;
    private String accountClass;
    private String accountHolderName;
    private AccountType accountType;
}

