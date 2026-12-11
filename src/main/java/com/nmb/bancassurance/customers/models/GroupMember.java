package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(
    name = "group_members",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_group_members_group_customer",
        columnNames = {"group_id", "customer_id"}
    )
)
public class GroupMember extends BaseModel<Object> {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    @Column(name = "added_by", length = 120)
    private String addedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private GroupMemberRole role;

    @PrePersist
    protected void prePersist() {
        if (joinedAt == null) {
            joinedAt = LocalDateTime.now();
        }
        if (role == null) {
            role = GroupMemberRole.MEMBER;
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
