package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.PhoneType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PhoneNumberDto {
    private String phoneNumber;
    private PhoneType phoneType;
    private boolean isPrimary;
    private boolean isSecondary;
}
