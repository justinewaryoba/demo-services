package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.FingerType;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class NinRequestDto {
    private String nin;
    private FingerType fingerType;
    private String fingerImage;

    public Map<String, String> toNidaVerificationRequest() {
        return Map.of(
            "nin", nin,
            "fcode", fingerType.name(),
            "fimg", fingerImage
        );
    }
}
