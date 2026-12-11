package com.nmb.bancassurance.customers.models;


import com.nmb.bancassurance.customers.dtos.ZoneDto;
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
@Table(name = "zones")
@EqualsAndHashCode(callSuper = true)
public class Zone extends BaseModel<ZoneDto> {
    @Column(name = "code", unique = true, nullable = false)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Override
    public ZoneDto toDTO() {
        return ZoneDto.builder()
                .id(getId())
                .code(code)
                .name(name)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
