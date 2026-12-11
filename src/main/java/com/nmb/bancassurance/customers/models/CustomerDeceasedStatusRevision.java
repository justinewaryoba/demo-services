package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.DeceasedStatusRevisionDto;
import com.nmb.bancassurance.customers.enumeration.DeceasedStatusRequestStatus;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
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
@Table(name = "customer_deceased_status_revisions")
public class CustomerDeceasedStatusRevision extends BaseModel<DeceasedStatusRevisionDto> {
    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeceasedStatusRequestStatus status;

    @Column(name = "remarks", nullable = false, length = 255)
    private String remarks;

    @Column(name = "file_id")
    private Long fileId;

    @Column(name = "file_url", length = 1000)
    private String fileUrl;

    @Column(name = "revised_by", nullable = false, length = 100)
    private String revisedBy;

    @Override
    public DeceasedStatusRevisionDto toDTO() {
        return DeceasedStatusRevisionDto.builder()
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
