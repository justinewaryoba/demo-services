package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.response.RegionResponseDto;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "regions")
@EqualsAndHashCode(callSuper = true)
public class Region extends BaseModel<RegionResponseDto> {
    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "napa_id", nullable = false, unique = true)
    private String napaId;

    @Column(name = "postcode")
    private String postcode;

    @Column(name = "tira_code")
    private String tiraCode;

    @OneToMany(mappedBy = "region", fetch = FetchType.EAGER)
    private List<District> districts;

    @Override
    public RegionResponseDto toDTO() {
        return RegionResponseDto.builder()
                .id(getId())
                .name(name)
                .code("EQ"+ getId())
                .tiraCode(tiraCode)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
