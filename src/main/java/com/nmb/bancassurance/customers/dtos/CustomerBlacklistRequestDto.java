package com.nmb.bancassurance.customers.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nmb.bancassurance.customers.enumeration.BlacklistCustomerType;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestType;
import com.nmb.bancassurance.customers.enumeration.RestrictionReason;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerBlacklistRequestDto {
    private Long id;
    private Long customerId;
    private String name;
    private String reference;
    private BlacklistCustomerType customerType;
    private BlacklistRequestType requestType;
    private BlacklistRequestStatus requestStatus;
    private RestrictionReason reason;
    private String narration;
    private Long fileId;
    private String fileUrl;
    private String createdBy;
    private String reviewedBy;
    private String resubmittedBy;
    private String createdAt;
    private String updatedAt;
    private String resubmittedAt;
}
