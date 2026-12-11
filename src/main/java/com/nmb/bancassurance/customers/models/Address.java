package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.response.AddressResponseDto;
import com.nmb.bancassurance.customers.enumeration.AddressType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@Entity
@Table(name = "addresses")
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
public class Address extends BaseModel<AddressResponseDto> {
    @Column(name = "street")
    private String street;

    @Column(name = "house_number")
    private String houseNumber;

    @Column(name = "postal_address")
    private String postalAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "address_type", nullable = false)
    private AddressType addressType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ward_id")
    private Ward ward;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Override
    public AddressResponseDto toDTO() {
        return AddressResponseDto.builder()
                .id(getId())
                .postalAddress(postalAddress)
                .houseNumber(houseNumber)
                .addressType(addressType)
                .street(street)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
