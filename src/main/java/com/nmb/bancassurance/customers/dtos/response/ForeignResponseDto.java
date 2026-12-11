package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.enumeration.CustomerStatus;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.ForeignerCustomerMapping;
import com.nmb.bancassurance.customers.models.Identification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Optional;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ForeignResponseDto {
    private String gender;
    private long id;
    private String customerId;
    private String name;
    private String durationOfStay;
    private String nationality;
    private String passportNumber;
    private CustomerStatus status;
    private ForeignerCustomerStatus foreignerStatus;

    public static ForeignResponseDto from(Customer customer, ForeignerCustomerMapping mapping, CustomerStatus status) {
        return ForeignResponseDto.builder()
                .gender(customer.getGender() != null ? customer.getGender().name() : null)
                .id(customer.getId())
                .customerId(customer.getUserNumber())
                .name(customer.getFullName())
                .durationOfStay(mapping != null ? mapping.getDurationOfStay() : null)
                .nationality(customer.getNationality() != null ? customer.getNationality().getName() : null)
                .passportNumber(resolvePassportNumber(customer))
                .status(status)
                .foreignerStatus(mapping != null ? mapping.getForeignerStatus() : null)
                .build();
    }

    private static String resolvePassportNumber(Customer customer) {
        return Optional.ofNullable(customer.getIdentifications())
                .orElse(List.of())
                .stream()
                .filter(i -> IdType.PASSPORT.equals(i.getIdType()))
                .map(Identification::getIdNumber)
                .findFirst()
                .orElse(null);
    }
}
