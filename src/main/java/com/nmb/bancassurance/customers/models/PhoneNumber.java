package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.PhoneNumberDto;
import com.nmb.bancassurance.customers.enumeration.PhoneType;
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
@Table(name = "phone_numbers")
@EqualsAndHashCode(callSuper = true)
public class PhoneNumber extends BaseModel<PhoneNumberDto> {
    @Column(name = "number", nullable = false, unique = true)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(name = "phone_type", nullable = false)
    private PhoneType phoneType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    public String getNumber() {
        return number.startsWith("255") ? "+" + number : number;
    }

    private boolean isPrimary() {
        return phoneType.equals(PhoneType.PRIMARY);
    }

    private boolean isSecondary() {
        return phoneType.equals(PhoneType.SECONDARY);
    }

    @Override
    public PhoneNumberDto toDTO() {
        return PhoneNumberDto.builder()
                .phoneType(phoneType)
                .phoneNumber(number)
                .isPrimary(isPrimary())
                .isSecondary(isSecondary())
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
