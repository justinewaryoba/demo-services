package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.PartnerStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InsurerDto {
    private Long id;
    private String name;
    private String email;
    private String logoUrl;
    private String accountNumber;
    private String insurerId;
    private String insurerCode;
    private String tiraCode;
    private String phoneNumber;
    private PartnerStatus status;
    private String registrationDate;
    private String registrationNumber;
}
