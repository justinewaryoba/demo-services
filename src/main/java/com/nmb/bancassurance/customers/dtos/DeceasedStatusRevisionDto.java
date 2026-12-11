package com.nmb.bancassurance.customers.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeceasedStatusRevisionDto {
    private Long id;
    private String remarks;
    private Long fileId;
    private String fileUrl;
    private String revisedBy;
    private String revisedAt;
}
