package com.nmb.bancassurance.customers.dtos.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.AddressType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AddressResponseDto {
    private Long id;
    private String street;
    private String wardName;
    private String regionName;
    private String houseNumber;
    private String districtName;
    private String postalAddress;
    private AddressType addressType;
}
