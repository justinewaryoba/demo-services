package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.CustomerDeceasedStatusRequestDto;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusAction;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestSource;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@Entity
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(name = "customer_deceased_status_requests")
public class CustomerDeceasedStatusRequest extends BaseModel<CustomerDeceasedStatusRequestDto> {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 20)
    private DeceasedStatusAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private DeceasedStatusRequestSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeceasedStatusRequestStatus status;

    @Column(name = "file_id", nullable = false)
    private Long fileId;

    @Column(name = "file_url", nullable = false, length = 1000)
    private String fileUrl;

    @Column(name = "source_reference", length = 100)
    private String sourceReference;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "account_number", length = 50)
    private String accountNumber;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(name = "reviewed_by", length = 50)
    private String reviewedBy;

    public boolean isPending() {
        return DeceasedStatusRequestStatus.PENDING.equals(status);
    }

    public boolean isAwaitingRevision() {
        return DeceasedStatusRequestStatus.REVISION_REQUESTED.equals(status);
    }

    @Override
    public CustomerDeceasedStatusRequestDto toDTO() {
        return CustomerDeceasedStatusRequestDto.builder()
         .id(getId())
         .customerId(customer.getId())
         .customerNumber(customer.getUserNumber())
         .requestType(action)
         .source(source)
         .requestStatus(status)
         .fileId(fileId)
         .fileUrl(fileUrl)
         .sourceReference(sourceReference)
         .reason(reason)
         .accountNumber(accountNumber)
         .remarks(remarks)
         .createdBy(createdBy)
         .reviewedBy(reviewedBy)
         .createdAt(DateFormatter.formatToDateTime(getCreatedAt()))
         .updatedAt(DateFormatter.formatToDateTime(getUpdatedAt()))
         .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return toAuditBody();
    }
}
