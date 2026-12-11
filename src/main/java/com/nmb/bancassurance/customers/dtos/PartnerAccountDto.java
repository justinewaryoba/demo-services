package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Objects;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PartnerAccountDto {
    private Long id;
    private String accountName;
    private AccountNature nature;
    private String accountNumber;
    private AccountStatus status;
    private CurrencyType currency;

    private AccountChangeRequestDto changeRequest;

    public AccountChangeRequestDto getChangeRequest() {
        if (changeRequest == null) { return null; }

        AccountChangeRequestDto acr = new AccountChangeRequestDto();

        if (!Objects.equals(this.accountName, changeRequest.getAccountName())) {
            acr.setAccountName(changeRequest.getAccountName());
        }

        if (!Objects.equals(this.accountNumber, changeRequest.getAccountNumber())) {
            acr.setAccountNumber(changeRequest.getAccountNumber());
        }

        if (!Objects.equals(this.currency, changeRequest.getCurrency())) {
            acr.setCurrency(changeRequest.getCurrency());
        }

        if (!Objects.equals(this.nature, changeRequest.getAccountNature())) {
            acr.setAccountNature(changeRequest.getAccountNature());
        }

        return acr;
    }
}
