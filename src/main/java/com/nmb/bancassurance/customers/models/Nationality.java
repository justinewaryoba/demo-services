package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.NationalityDto;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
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
@Table(name = "nationalities")
@EqualsAndHashCode(callSuper = true)
public class Nationality extends BaseModel<NationalityDto> {
    @Column(name = "name", nullable = false, unique = true)
    private String name;
    @Column(name = "country")
    private String country;
    @Column(name = "code", nullable = false, unique = true)
    private String code;
    @Column(name = "iso_code", nullable = false, unique = true)
    private String isoCode;

    @Override
    public NationalityDto toDTO() {
        return NationalityDto.builder()
                .id(getId())
                .name(name)
                .country(country)
                .code(code)
                .isoCode(isoCode)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
