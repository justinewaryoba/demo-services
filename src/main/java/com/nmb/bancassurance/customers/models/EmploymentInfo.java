package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.EmploymentDto;
import com.nmb.bancassurance.customers.enumeration.EmploymentStatus;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "employment_info")
@EqualsAndHashCode(callSuper = true)
public class EmploymentInfo extends BaseModel<EmploymentDto> {

    @Column(name = "employer_name")
    private String employerName;

    @Column(name = "employer_contact")
    private String employerContact;

    @Column(name = "occupation")
    private String occupation;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status")
    private EmploymentStatus employmentStatus;

    @Column(name = "employment_duration")
    private String employmentDuration;

    @OneToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id")
    private Customer customer;

    @Override
    public EmploymentDto toDTO() {
        return EmploymentDto.builder()
                .occupation(occupation)
                .employerName(employerName)
                .employerContact(employerContact)
                .employmentStatus(employmentStatus)
                .employmentDuration(employmentDuration)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
