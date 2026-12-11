package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.enumeration.OrganizationRole;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(name = "organization_members")
public class OrganizationMember extends BaseModel<Object> {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private OrganizationRole role;

    @Column(name = "added_by", length = 120)
    private String addedBy;

    @PrePersist
    protected void prePersist() {
        if (role == null) {
            role = OrganizationRole.STAFF;
        }
    }

    @Override
    public Object toDTO() {
        return null;
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
