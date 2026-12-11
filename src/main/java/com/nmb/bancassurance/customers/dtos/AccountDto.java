package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccountDto {
    private Long id;
    private String bankName;
    private Boolean isVerified;
    private Boolean isPersonal;
    private String accountClass;
    private String accountNumber;
    private CurrencyType currency;
    private AccountType accountType;
    private String accountHolderName;
}
