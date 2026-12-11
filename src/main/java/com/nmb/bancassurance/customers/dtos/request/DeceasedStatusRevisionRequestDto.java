package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeceasedStatusRevisionRequestDto {
    @NotBlank(message = "Revision remarks are required")
    @Size(max = 255, message = "Revision remarks must not exceed 255 characters")
    private String remarks;
}
