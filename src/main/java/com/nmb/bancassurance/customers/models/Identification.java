package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.IdentificationDto;
import com.nmb.bancassurance.customers.enumeration.IdType;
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
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Table(name = "customer_identifications")
public class Identification extends BaseModel<IdentificationDto> {

    @Column(name = "id_number", nullable = false, unique = true)
    private String idNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "id_type", nullable = false)
    private IdType idType;

    @Column(name = "id_url")
    private String idUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Override
    public IdentificationDto toDTO() {
        return IdentificationDto.builder()
                .id(getId())
                .idUrl(idUrl)
                .idType(idType)
                .idNumber(idNumber)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
