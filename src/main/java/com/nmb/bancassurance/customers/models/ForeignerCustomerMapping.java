package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.ForeignerCustomerMappingDto;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@Entity
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "foreigner_customer_mapping")
@EqualsAndHashCode(callSuper = true)
public class ForeignerCustomerMapping extends BaseModel<ForeignerCustomerMappingDto> {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false, unique = true)
    private Customer customer;

    @Column(name = "duration_of_stay")
    private String durationOfStay;

    @Column(name = "physical_address")
    private String physicalAddress;

    @Column(name = "local_contact_name")
    private String localContactName;

    @Column(name = "local_contact_phone")
    private String localContactPhone;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "foreigner_status", nullable = false)
    private ForeignerCustomerStatus foreignerStatus = ForeignerCustomerStatus.ACTIVE;

    @Override
    public ForeignerCustomerMappingDto toDTO() {
        return ForeignerCustomerMappingDto.builder()
                .id(getId())
                .customerId(customer != null ? customer.getId() : null)
                .durationOfStay(durationOfStay)
                .physicalAddress(physicalAddress)
                .localContactName(localContactName)
                .localContactPhone(localContactPhone)
                .foreignerStatus(foreignerStatus)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return this.toAuditBody();
    }
}
