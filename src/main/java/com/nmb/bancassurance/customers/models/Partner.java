package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.InsurerDto;
import com.nmb.bancassurance.customers.enumeration.PartnerStatus;
import com.nmb.bancassurance.customers.enumeration.PartnerType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;
import java.util.List;

import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDateTime;

@Data
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "partners")
@EqualsAndHashCode(callSuper = true)
public class Partner extends BaseModel<InsurerDto> {
    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "logo_url")
    private String logoUrl;

    @Column(name = "email")
    private String email;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "registration_date", nullable = false)
    private Date registrationDate;

    @Column(name = "registration_number", unique = true, nullable = false)
    private String registrationNumber;

    @Column(name = "insurer_code", unique = true, nullable = false)
    private String insurerCode;

    @Column(name = "tira_code", length = 15)
    private String tiraCode;

    @Column(name = "partner_type")
    @Enumerated(EnumType.STRING)
    private PartnerType partnerType;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private PartnerStatus status;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "partner", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PartnerAccount> accounts;

    @Override
    public InsurerDto toDTO() {
        return InsurerDto.builder()
                .name(name)
                .id(getId())
                .email(email)
                .status(status)
                .logoUrl(logoUrl)
                .insurerId(insurerCode)
                .insurerCode(insurerCode)
                .tiraCode(tiraCode)
                .phoneNumber(phoneNumber)
                .registrationNumber(registrationNumber)
                .registrationDate(formatToDateTime(registrationDate))
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return this.toAuditBody();
    }
}
