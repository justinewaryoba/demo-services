package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Valid
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateNMBNonIndividualCustomerReq {
    @NotBlank(message = "Organization name is required")
    @Size(min = 2, max = 150, message = "Organization name must be between 2 and 150 characters")
    private String organizationName;

    @NotBlank(message = "VRN number is required")
    @Size(min = 10, max = 20, message = "VRN number must be between 10 and 20 characters")
    private String vrnNumber;
}
