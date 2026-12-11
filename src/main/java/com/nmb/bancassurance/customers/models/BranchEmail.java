package com.nmb.bancassurance.customers.models;


import com.nmb.bancassurance.customers.dtos.BranchEmailDto;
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
@Table(name = "branch_emails")
@EqualsAndHashCode(callSuper = false)
public class BranchEmail extends BaseModel<BranchEmailDto> {
    @Column(name = "email", length = 100, nullable = false)
    private String email;

    @JoinColumn(name = "branch_id", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY)
    private Branch branch;

    @Override
    public BranchEmailDto toDTO() {
        return BranchEmailDto.builder()
                .id(getId())
                .email(email)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }

    public static BranchEmail of(String email, Branch branch) {
        return BranchEmail.builder()
                .email(email)
                .branch(branch)
                .build();
    }
}
