package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ContactDto {
    private String address;
    private String email;
    private String mobile;
    private String region;
    private String postcode;
    private String district;
    private String regionTiraCode;
    private String districtTiraCode;
}
