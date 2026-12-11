package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.AccountStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
public class UpdatePartnerAccountDto {
    @NotNull(message = "Account status cannot be null")
    @ValidEnum(enumClass = AccountStatus.class, message = "Invalid account status")
    private AccountStatus status;

    private String reason;

    @AssertTrue(message = "Reason must be provided when status is SUSPENDED")
    public boolean isReasonProvidedWhenSuspended() {
        if (AccountStatus.SUSPENDED.equals(status)) {
            return reason != null && !reason.trim().isEmpty() && reason.length() >= 5;
        }
        return true;
    }
}
