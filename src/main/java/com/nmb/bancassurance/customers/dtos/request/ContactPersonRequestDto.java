package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactPersonRequestDto {
    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50, message = "FullName must be between 2 and 50 characters")
    private String fullName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?\\d{10,13}$", message = "Please provide a valid phone number")
    private String phoneNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    @NotNull(message = "Partner ID is required")
    @Positive(message = "Partner ID must be a positive number")
    private Long partnerId;

    @NotNull(message = "Role ID is required")
    @Positive(message = "Role ID must be a positive number")
    private Long roleId;
}
