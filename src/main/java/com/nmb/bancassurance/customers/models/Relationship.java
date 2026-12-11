package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.RelationshipDto;
import com.nmb.bancassurance.customers.enumeration.RelationType;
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
@Table(name = "customer_relationships")
public class Relationship extends BaseModel<RelationshipDto> {

    @Column(name = "name", nullable = false, length = 30)
    private String name;

    @Column(name = "nhif_id", length = 30)
    private String nhifID;

    @Column(name = "description", length = 100)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", length = 15)
    private RelationType relationType;

    @Override
    public RelationshipDto toDTO() {
        return RelationshipDto.builder()
                .name(name)
                .id(getId())
                .nhifId(nhifID)
                .description(description)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
