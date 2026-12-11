package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.response.WardResponseDto;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Entity
@Table(name = "wards")
@EqualsAndHashCode(callSuper = true)
public class Ward extends BaseModel<WardResponseDto> {
    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "napa_id", nullable = false, unique = true)
    private String napaId;

    @Column(name = "postcode")
    private String postcode;

    @ManyToOne
    @JoinColumn(name = "district_id")
    private District district;

    @Override
    public WardResponseDto toDTO() {
        return WardResponseDto.builder()
                .id(this.getId())
                .name(name)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
