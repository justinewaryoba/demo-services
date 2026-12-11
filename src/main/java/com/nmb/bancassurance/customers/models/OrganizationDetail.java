package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.OrganizationDto;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Data
@Entity
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "organization_details")
@EqualsAndHashCode(callSuper = true)
public class OrganizationDetail extends BaseModel<OrganizationDto> {
    @Column(name = "registration_date")
    private Date registrationDate;

    @Column(name = "registration_number", unique = true)
    private String registrationNumber;

    @Column(name = "business_type")
    private String businessType;

    @Column(name = "vrn_number", nullable = false, unique = true)
    private String vrnNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_of_registration")
    private Nationality countryOfRegistration;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Override
    public OrganizationDto toDTO() {
        return OrganizationDto.builder()
                .id(getId())
                .countryOfRegistration(countryOfRegistration)
                .businessType(businessType)
                .registrationDate(registrationDate)
                .vrnNumber(vrnNumber)
                .registrationNumber(registrationNumber)
                .customer(customer)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }

}
