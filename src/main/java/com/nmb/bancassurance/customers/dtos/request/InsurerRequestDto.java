package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.PartnerStatus;
import com.nmb.bancassurance.customers.enumeration.PartnerType;
import com.nmb.bancassurance.customers.models.Partner;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsurerRequestDto {
    @NotBlank(message = "Name is required")
    @Size(min = 3, max = 100, message = "Name must be between 3 and 100 characters")
    private String name;

    @Positive(message = "File ID must be a positive number")
    private Long fileId;

    @NotBlank(message = "Registration Number is required")
    @Size(min = 3, max = 50, message = "Registration Number must be between 3 and 50 characters")
    private String registrationNumber;

    @Size(max = 15, message = "TIRA code must be at most 15 characters")
    private String tiraCode;

    @NotNull(message = "Registration Date is required")
    @PastOrPresent(message = "Registration date must be in the past or present")
    @JsonDeserialize(using = FlexibleDateDeserializer.class)
    private Date registrationDate;

    @NotBlank(message = "Contact phone number is required")
    @Pattern(regexp = AppConstants.PHONE_NUMBER_PATTERN, message = "Please provide a valid phone number format")
    private String phoneNumber;

    @NotBlank(message = "Contact email is required")
    @Size(min = 3, max = 50, message = "Contact email must be between 3 and 50 characters")
    @Email(message = "Contact email must be a valid email address")
    private String email;

    public Partner toInsurerModel(){
        return Partner.builder()
                .name(name)
                .email(email)
                .status(PartnerStatus.ACTIVE)
                .partnerType(PartnerType.INSURER)
                .registrationDate(registrationDate)
                .registrationNumber(registrationNumber)
                .tiraCode(tiraCode)
                .phoneNumber(phoneNumber.replace("\\d", ""))
                .build();
    }
}
