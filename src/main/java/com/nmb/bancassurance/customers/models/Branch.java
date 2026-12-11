package com.nmb.bancassurance.customers.models;


import com.nmb.bancassurance.customers.dtos.BranchDto;
import com.nmb.bancassurance.customers.dtos.BranchEmailDto;
import com.nmb.bancassurance.customers.enumeration.Jurisdiction;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "branches")
@EqualsAndHashCode(callSuper = true)
public class Branch extends BaseModel<BranchDto> {
    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "code", unique = true, nullable = false)
    private String code;

    @Column(name = "region")
    private String region;

    @Column(name = "district")
    private String district;

    @Column(name = "tira_sales_point_code")
    private String tiraSalesPointCode;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @OneToMany(mappedBy = "branch", fetch = FetchType.EAGER)
    private List<BranchEmail> managerEmails;

    @Override
    public BranchDto toDTO() {
        BranchDto branchDto = BranchDto.builder()
                .id(getId())
                .name(name)
                .code(code)
                .region(region)
                .district(district)
                .latitude(latitude)
                .longitude(longitude)
                .tiraSalesPointCode(tiraSalesPointCode)
                .zoneCode(zone != null ? zone.getCode() : null)
                .zoneName(zone != null ? zone.getName() : null)
                .jurisdiction(Jurisdiction.fromRegion(region))
                .build();

        if (managerEmails != null) {
            List<BranchEmailDto> emailDtos = managerEmails.stream()
                    .map(BranchEmail::toDTO)
                    .toList();

            branchDto.setManagerialEmails(emailDtos);
        }

        return branchDto;
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
