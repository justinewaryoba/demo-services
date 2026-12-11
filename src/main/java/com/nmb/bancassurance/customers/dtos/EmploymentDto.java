package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.EmploymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmploymentDto {
    private String occupation;
    private String employerName;
    private String employerContact;
    private String employmentDuration;
    private EmploymentStatus employmentStatus;
}
