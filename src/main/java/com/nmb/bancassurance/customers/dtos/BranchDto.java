package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.Jurisdiction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BranchDto {
    private Long id;
    private String name;
    private String code;
    private String region;
    private String district;
    private Double latitude;
    private Double longitude;
    private String tiraSalesPointCode;
    private String zoneCode;
    private String zoneName;
    private Jurisdiction jurisdiction;
    private List<BranchEmailDto> managerialEmails;
}
