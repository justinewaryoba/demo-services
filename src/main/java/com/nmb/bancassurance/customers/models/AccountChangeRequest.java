package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.AccountChangeRequestDto;
import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import com.nmb.bancassurance.customers.enumeration.AccountNature;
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
@Table(name = "account_change_requests")
public class AccountChangeRequest extends BaseModel<AccountChangeRequestDto> {
    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 5)
    private CurrencyType currency;

    @Column(name = "account_name", nullable = false, length = 100)
    private String accountName;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_nature", nullable = false, length = 10)
    private AccountNature accountNature;

    @Column(name = "account_description")
    private String accountDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AccountChangeRequestStatus status;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "created_by", length = 50, nullable = false)
    private String createdBy;

    @Column(name = "reviewed_by", length = 50)
    private String reviewedBy;

    @ManyToOne
    @JoinColumn(name = "nmb_account_id", referencedColumnName = "id")
    private NmbAccount nmbAccount;

    @ManyToOne
    @JoinColumn(name = "partner_account_id", referencedColumnName = "id")
    private PartnerAccount partnerAccount;

    @Override
    public AccountChangeRequestDto toDTO() {
        return AccountChangeRequestDto.builder()
                .id(getId())
                .status(status)
                .currency(currency)
                .accountName(accountName)
                .accountNumber(accountNumber)
                .accountNature(accountNature)
                .accountDescription(accountDescription)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
