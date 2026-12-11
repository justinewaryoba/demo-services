package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.BlacklistRevisionDto;
import com.nmb.bancassurance.customers.enumeration.BlacklistRequestStatus;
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
@Table(name = "customer_blacklist_revisions")
public class CustomerBlacklistRevision extends BaseModel<BlacklistRevisionDto> {
    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BlacklistRequestStatus status;

    @Column(name = "remarks", nullable = false, length = 255)
    private String remarks;

    @Column(name = "file_id")
    private Long fileId;

    @Column(name = "file_url", length = 1000)
    private String fileUrl;

    @Column(name = "revised_by", nullable = false, length = 100)
    private String revisedBy;

    @Override
    public BlacklistRevisionDto toDTO() {
        return BlacklistRevisionDto.builder()
         .id(getId())
         .remarks(remarks)
         .fileId(fileId)
         .fileUrl(fileUrl)
         .revisedBy(revisedBy)
         .revisedAt(DateFormatter.formatToDateTime(getCreatedAt()))
         .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return toAuditBody();
    }
}
