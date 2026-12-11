package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.PartnerAccountDto;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@Entity
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "nmb_accounts")
@EqualsAndHashCode(callSuper = false)
public class NmbAccount extends BaseModel<PartnerAccountDto> {
    @Column(name = "account_name", nullable = false)
    private String accountName;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_nature", nullable = false)
    private AccountNature accountNature;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private CurrencyType currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    @Override
    public PartnerAccountDto toDTO() {
        return PartnerAccountDto.builder()
                .id(getId())
                .status(status)
                .currency(currency)
                .nature(accountNature)
                .accountName(accountName)
                .accountNumber(accountNumber)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return String.format("Account Name: %s, Account Number: %s, Nature: %s, Currency: %s, Status: %s", accountName, accountNumber, accountNature, currency, status);
    }
}
