package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccountChangeRequestDto {
    private Long id;
    private String accountName;
    private String accountNumber;
    private CurrencyType currency;
    private String accountDescription;
    private AccountNature accountNature;
    private AccountChangeRequestStatus status;
}
