package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.CustomerBlacklistRequestDto;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Optional;

@Data
@Entity
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(name = "customer_blacklist_requests")
public class CustomerBlacklistRequest extends BaseModel<CustomerBlacklistRequestDto> {
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_type", nullable = false, length = 20)
    private BlacklistCustomerType customerType;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 10)
    private BlacklistRequestType requestType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BlacklistRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 40)
    private RestrictionReason reason;

    @Column(name = "narration")
    private String narration;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "file_id")
    private Long fileId;

    @Column(name = "file_url", length = 1000)
    private String fileUrl;

    @Column(name = "created_by", length = 50, nullable = false)
    private String createdBy;

    @Column(name = "reviewed_by", length = 50)
    private String reviewedBy;

    public Optional<CustomerStatus> resultingRestriction() {
        return requestType.restrictionAt(status);
    }

    public boolean isPending() {
        return BlacklistRequestStatus.PENDING.equals(status);
    }

    public boolean isAwaitingRevision() {
        return BlacklistRequestStatus.REVISION_REQUESTED.equals(status);
    }

    @Override
    public CustomerBlacklistRequestDto toDTO() {
        return CustomerBlacklistRequestDto.builder()
         .id(getId())
         .customerId(customerId)
         .customerType(customerType)
         .requestType(requestType)
         .requestStatus(status)
         .reason(reason)
         .narration(narration)
         .fileId(fileId)
         .fileUrl(fileUrl)
         .createdBy(createdBy)
         .reviewedBy(reviewedBy)
         .createdAt(DateFormatter.formatToDateTime(getCreatedAt()))
         .updatedAt(DateFormatter.formatToDateTime(getUpdatedAt()))
         .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return this.toAuditBody();
    }
}
