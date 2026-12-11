package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.response.DistrictResponseDto;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Data
@Table(name = "districts")
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class District extends BaseModel<DistrictResponseDto> {
    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "napa_id", nullable = false, unique = true)
    private String napaId;

    @Column(name = "postcode")
    private String postcode;

    @Column(name = "tira_code")
    private String tiraCode;

    @ManyToOne
    @JoinColumn(name = "region_id")
    private Region region;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "district")
    private List<Ward> wards;

    @Override
    public DistrictResponseDto toDTO() {
        return DistrictResponseDto.builder()
                .id(this.getId())
                .name(name)
                .tiraCode(tiraCode)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
