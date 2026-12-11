package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.organization.OrganizationDto;
import com.nmb.bancassurance.customers.enumeration.OrganizationStatus;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDateTime;

@Data
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "organizations")
@EqualsAndHashCode(callSuper = false)
public class Organization extends BaseModel<OrganizationDto> {
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "registration_number", length = 150)
    private String registrationNumber;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "reference", nullable = false, unique = true, length = 50)
    private String reference;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "residential_house_number", length = 50)
    private String residentialHouseNumber;

    @Column(name = "residential_postal_address", length = 50)
    private String residentialPostalAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "residential_ward_id")
    private Ward residentialWard;

    @Column(name = "business_type", length = 255)
    private String businessType;

    @Column(name = "contact_person_full_name", length = 255)
    private String contactPersonFullName;

    @Column(name = "contact_person_phone", length = 20)
    private String contactPersonPhone;

    @Column(name = "contact_person_email", length = 100)
    private String contactPersonEmail;

    @Column(name = "registration_date")
    @Temporal(TemporalType.TIMESTAMP)
    @SuppressWarnings("java:S2143") // legacy java.util.Date column kept for persistence compatibility
    private java.util.Date registrationDate;

    @Column(name = "vrn_number", length = 50)
    private String vrnNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_of_registration_id")
    private Nationality countryOfRegistration;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrganizationStatus status;

    @Override
    public OrganizationDto toDTO() {
        return OrganizationDto.builder()
                .id(getId())
                .organizationName(name)
                .registrationNumber(registrationNumber)
                .reference(reference)
                .businessType(businessType)
                .countryOfRegistration(countryOfRegistration != null
                        ? OrganizationDto.CountryOfRegistrationDto.builder()
                                .id(countryOfRegistration.getId())
                                .name(countryOfRegistration.getName())
                                .code(countryOfRegistration.getCode())
                                .build()
                        : null)
                .vrnNumber(vrnNumber)
                .registrationDate(registrationDate != null ? formatToDateTime(registrationDate) : null)
                .status(status)
                .createdBy(createdBy)
                .updatedBy(updatedBy)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
