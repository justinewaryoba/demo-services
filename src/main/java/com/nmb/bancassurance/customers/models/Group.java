package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.GroupDto;
import com.nmb.bancassurance.customers.enumeration.GroupStatus;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.util.StringUtils;

import java.util.List;

@Data
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "groups")
@EqualsAndHashCode(callSuper = false)
public class Group extends BaseModel<GroupDto> {
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "street", length = 150)
    private String street;

    @Column(name = "member_count")
    private Long memberCount;

    @Column(name = "reference", nullable = false, unique = true)
    private String reference;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "branch_code", length = 10)
    private String branchCode;

    @Column(name = "branch_name", length = 150)
    private String branchName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private District district;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ward ward;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private GroupStatus status;

    @Column(name = "registration_number", length = 150, unique = true)
    private String registrationNumber;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<GroupMember> members;

    @Override
    public GroupDto toDTO() {
        Customer.Actor creator = StringUtils.hasText(createdBy) ? Customer.Actor.builder().fullName(createdBy).build() : null;

        GroupDto groupDto = GroupDto.builder()
                .name(name)
                .id(getId())
                .email(email)
                .street(street)
                .status(status)
                .createdBy(creator)
                .updatedBy(updatedBy)
                .reference(reference)
                .phoneNumber(phoneNumber)
                .numberOfMembers(memberCount)
                .updatedAt(getUpdatedAt() != null ? DateFormatter.formatToDate(getUpdatedAt()) : null)
                .createdAt(getCreatedAt() != null ? DateFormatter.formatToDate(getCreatedAt()) : null)
                .build();

        if (district != null && district.getRegion() != null) {
            groupDto.setDistrict(district.toDTO());
            groupDto.setRegion(district.getRegion().toDTO());
        }

        if (ward != null) {
            groupDto.setWard(ward.toDTO());
        }

        return groupDto;
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
