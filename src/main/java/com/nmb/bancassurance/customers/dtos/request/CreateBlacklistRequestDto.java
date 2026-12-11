package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestType;
import com.nmb.bancassurance.customers.enumeration.RestrictionReason;
import com.nmb.bancassurance.customers.models.CustomerBlacklistRequest;
import com.nmb.bancassurance.securitylibrary.utilities.AccessControlUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBlacklistRequestDto {
    @NotNull(message = "Customer type is required")
    private BlacklistCustomerType customerType;

    @NotNull(message = "Customer ID is required")
    @Positive(message = "Customer ID must be a positive number")
    private Long customerId;

    @NotNull(message = "Reason is required")
    private RestrictionReason reason;

    @NotBlank(message = "Narration is required")
    @Size(max = 255, message = "Narration cannot exceed 255 characters")
    private String narration;

    @Positive(message = "Attachment file id must be a positive number")
    private Long attachmentFileId;

    public CustomerBlacklistRequest toModel(BlacklistRequestType requestType) {
        return CustomerBlacklistRequest.builder()
         .customerId(customerId)
         .customerType(customerType)
         .requestType(requestType)
         .status(BlacklistRequestStatus.PENDING)
         .reason(reason)
         .narration(narration)
         .createdBy(AccessControlUtils.getCurrentUsername())
         .build();
    }
}
