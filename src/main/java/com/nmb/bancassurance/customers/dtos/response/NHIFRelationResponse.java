package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NHIFRelationResponse {
    private int statusCode;
    private String message;
    private boolean status;
    private List<NHIFRelationDto> data;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NHIFRelationDto {
        private Long relationshipID;
        private String relationshipName;
    }

    public boolean isSuccessful() { return statusCode == 600; }

    public boolean isValid() { return isSuccessful() && data != null && !data.isEmpty(); }
}
