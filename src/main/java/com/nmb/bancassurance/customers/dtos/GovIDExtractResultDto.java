package com.nmb.bancassurance.customers.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GovIDExtractResultDto {
    private String fullName;
    private String dateOfBirth;
    private String idNumber;
    private String address;
    private String nationality;
    private String expiryDate;
    private String issuingCountry;
}
