package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.Nationality;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class OrganizationDto {
    private Long id;
    private String name;
    private Date registrationDate;
    private String registrationNumber;
    private String businessType;
    private String vrnNumber;
    private Nationality countryOfRegistration;
    private Customer customer;
}
