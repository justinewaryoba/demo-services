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
@EqualsAndHashCode(callSuper = false)
@Table(name = "partner_accounts")
public class PartnerAccount extends BaseModel<PartnerAccountDto> {
    @ManyToOne
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Column(name = "account_name", nullable = false)
    private String accountName;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_nature", nullable = false)
    private AccountNature accountNature;

    @Column(name = "account_description")
    private String accountDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private CurrencyType currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    @Column(name = "remarks")
    private String remarks;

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
        return "Partner: " + (partner != null ? partner.getName() : "Unknown");
    }
}
