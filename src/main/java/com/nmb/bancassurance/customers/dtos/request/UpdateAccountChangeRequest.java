package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.AccountChangeRequestStatus;
import jakarta.validation.constraints.AssertTrue;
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
@SuppressWarnings("unused")
public class UpdateAccountChangeRequest {
    @NotNull(message = "Status cannot be null")
    private AccountChangeRequestStatus status;

    @Size(min = 3, max = 200, message = "Remarks should be between 3 and 200 characters")
    private String remarks;

    @AssertTrue(message = "Remarks must be provided when status is REJECTED")
    public boolean hasProvidedRemarks() {
        if (AccountChangeRequestStatus.REJECTED.equals(status)) {
            return remarks != null && !remarks.trim().isEmpty();
        }
        return true;
    }
}
