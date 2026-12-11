package com.nmb.bancassurance.customers.dtos;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NationalityDto {
    private Long id;
    private String name;
    private String country;
    private String code;
    private String isoCode;
}

