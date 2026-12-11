package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.FingerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountVerificationRequest {
    @NotNull(message = "Account ID cannot be null")
    @Positive(message = "Account ID must be a positive number")
    private Long accountId;

    @NotNull(message = "Finger code cannot is required")
    @ValidEnum(enumClass = FingerType.class, message = "Finger code must be one of the valid finger types")
    private FingerType fingerCode;

    @NotBlank(message = "Finger print scan is required")
    @Size(min = 50, message = "Finger print scan must be at least 50 characters long")
    private String fingerPrintScan;

    public Map<String, Object> toVerificationReq(String accountNumber) {
        Map<String, Object> verificationReq = new HashMap<>();

        verificationReq.put("fingerCode", this.fingerCode);
        verificationReq.put("accountNumber", accountNumber);
        verificationReq.put("fingerprintScan", this.fingerPrintScan);

        return verificationReq;
    }
}
