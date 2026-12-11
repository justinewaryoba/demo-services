package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "customer_accounts")
@EqualsAndHashCode(callSuper = true)
public class Account extends BaseModel<AccountDto> {
    @Column(name = "bank_name", nullable = false)
    private String bankName;

    @Column(name = "branch_code")
    private String branchCode;

    @Column(name = "account_number")
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false)
    private AccountType accountType;

    @Column(name = "account_holder_name", nullable = false)
    private String accountHolderName;

    @Column(name = "is_verified", nullable = false, columnDefinition = "boolean default false")
    private boolean isVerified;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency_type", nullable = false)
    private CurrencyType currencyType;

    @Column(name = "account_class", length = 25)
    private String accountClass;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    private boolean isPersonal() {
        return AccountType.PERSONAL.equals(accountType);
    }

    @Override
    public AccountDto toDTO() {
        return AccountDto.builder()
                .id(getId())
                .bankName(bankName)
                .currency(currencyType)
                .isVerified(isVerified)
                .isPersonal(isPersonal())
                .accountType(accountType)
                .accountClass(accountClass)
                .accountNumber(accountNumber)
                .accountHolderName(accountHolderName)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
