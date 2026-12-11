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
public class AutomaticDeceasedStatusRequestDto {
    @NotNull(message = "Evidence attachment is required")
    @Positive(message = "Evidence attachment ID must be positive")
    private Long attachmentFileId;

    @NotBlank(message = "Source reference is required")
    @Size(max = 100, message = "Source reference must not exceed 100 characters")
    private String sourceReference;

    @NotBlank(message = "Reason is required")
    @Size(max = 255, message = "Reason must not exceed 255 characters")
    private String reason;
}
