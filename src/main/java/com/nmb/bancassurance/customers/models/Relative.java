package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.RelativeDto;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseUserModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Data
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "relatives")
@EqualsAndHashCode(callSuper = true)
public class Relative extends BaseUserModel<RelativeDto> {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "relationship_id")
    private Relationship relationship;

    @Column(name = "address", length = 50)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Column(name = "date_of_birth", nullable = false)
    private Date dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "id_type", length = 20)
    private IdType idType;

    @Column(name = "id_number", length = 50)
    private String idNumber;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "dependent_number", length = 20)
    private String dependentNumber;

    @Transient
    private int getAge() {
        if (dateOfBirth == null) {
            return 0;
        }
        return DateFormatter.calculateAgeFromDate(dateOfBirth);
    }

    @Override
    public String getFullName() {
        String first = getFirstName();
        String middle = getMiddleName();
        String last = getLastName();
        if (middle == null || middle.isBlank()) {
            return String.format("%s %s", first, last);
        }
        return String.format("%s %s %s", first, middle, last);
    }

    @Override
    public RelativeDto toDTO() {
        return RelativeDto.builder()
                .id(getId())
                .address(address)
                .idNumber(idNumber)
                .fullName(getFullName())
                .lastName(getLastName())
                .phoneNumber(phoneNumber)
                .firstName(getFirstName())
                .middleName(getMiddleName())
                .dependentNumber(dependentNumber)
                .idType(idType != null ? idType.name() : null)
                .gender(gender != null ? gender.name() : null)
                .dob(DateFormatter.formatToDateTime(dateOfBirth))
                .createdAt(DateFormatter.formatToDateTime(getCreatedAt()))
                .relationToOwner(relationship != null ? relationship.getName() : "Sibling")
                .relationship(relationship != null ? relationship.toDTO() : null)
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
