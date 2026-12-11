package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeceasedStatusDecisionDto {
    @NotNull(message = "Decision is required")
    private DeceasedStatusRequestStatus status;

    @Size(max = 255, message = "Decision remarks must not exceed 255 characters")
    private String remarks;

    public boolean isApproval() {
        return DeceasedStatusRequestStatus.APPROVED.equals(status);
    }

    public boolean isRejection() {
        return DeceasedStatusRequestStatus.REJECTED.equals(status);
    }

    public boolean isNotADecision() {
        return !isApproval() && !isRejection();
    }

    public boolean isMissingRejectionRemarks() {
        return isRejection() && (remarks == null || remarks.isBlank());
    }
}
