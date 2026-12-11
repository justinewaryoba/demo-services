package com.nmb.bancassurance.customers.dtos;

import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDeceasedStatusRequestDto {
    private Long id;
    private Long customerId;
    private String customerNumber;
    private DeceasedStatusAction requestType;
    private DeceasedStatusRequestSource source;
    private DeceasedStatusRequestStatus requestStatus;
    private Long fileId;
    private String fileUrl;
    private String sourceReference;
    private String reason;
    private String accountNumber;
    private String remarks;
    private String createdBy;
    private String reviewedBy;
    private String resubmittedBy;
    private String createdAt;
    private String updatedAt;
    private String resubmittedAt;
}
