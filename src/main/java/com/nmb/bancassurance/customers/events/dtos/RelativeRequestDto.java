package com.nmb.bancassurance.customers.events.dtos;

import com.nmb.bancassurance.customers.dtos.RelativeDto;
import com.nmb.bancassurance.customers.models.Relative;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RelativeRequestDto extends RelativeDto {
    private Long customerId;
    private String accountNumber;
    private String dependentNumber;

    public Relative toRelativeModel() {
        return Relative.builder()
                .gender(getGender())
                .idType(getIdType())
                .address(getAddress())
                .address(getAddress())
                .idNumber(getIdNumber())
                .lastName(getLastName())
                .firstName(getFirstName())
                .middleName(getMiddleName())
                .phoneNumber(getPhoneNumber())
                .dependentNumber(dependentNumber)
                .dateOfBirth(DateFormatter.parseDate(getDob()))
                .build();
    }

    public String validate() {
        if (customerId != null && customerId <= 0) {
            return "Valid customer ID is required.";
        }
        if (getFirstName() == null || getFirstName().isEmpty()) {
            return "First name is required.";
        }
        if (getLastName() == null || getLastName().isEmpty()) {
            return "Last name is required.";
        }
        if (getDob() == null || getDob().isEmpty()) {
            return "Date of birth is required.";
        }
        if (getRelationToOwner() == null) {
            return "Relation to owner is required.";
        }
        if (getGender() == null) {
            return "Gender is required.";
        }
        return null;
    }
}
