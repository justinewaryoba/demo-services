package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.EmailType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EmailAddressDto {
    private String emailAddress;
    private EmailType emailType;
    private boolean isPrimary;
    private boolean isSecondary;
}
