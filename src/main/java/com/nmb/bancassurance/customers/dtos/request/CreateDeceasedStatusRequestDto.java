package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDeceasedStatusRequestDto {
    @NotNull(message = "Evidence attachment is required")
    @Positive(message = "Evidence attachment ID must be positive")
    private Long attachmentFileId;

    @NotBlank(message = "Reason is required")
    @Size(max = 255, message = "Reason must not exceed 255 characters")
    private String reason;

    @Size(max = 50, message = "Account number must not exceed 50 characters")
    private String accountNumber;
}
