package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResubmitAttachmentDto {
    @NotNull(message = "Evidence attachment is required")
    @Positive(message = "Evidence attachment ID must be positive")
    private Long attachmentFileId;
}
