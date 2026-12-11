package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import static com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus.APPROVED;
import static com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus.REJECTED;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlacklistDecisionDto {
    @NotNull(message = "Decision is required")
    private BlacklistRequestStatus status;

    @Size(max = 255, message = "Remarks cannot exceed 255 characters")
    private String remarks;

    public boolean isApproval() {
        return APPROVED.equals(status);
    }

    public boolean isMissingRejectionRemarks() {
        return REJECTED.equals(status) && (remarks == null || remarks.isBlank());
    }

    public boolean isNotADecision() {
        return !APPROVED.equals(status) && !REJECTED.equals(status);
    }
}
