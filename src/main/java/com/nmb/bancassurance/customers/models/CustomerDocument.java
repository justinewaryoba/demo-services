package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.CustomerDocumentDto;
import com.nmb.bancassurance.customers.enumeration.CustomerDocumentType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.proxy.HibernateProxy;

import java.util.Objects;

@Entity
@SuperBuilder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "customer_documents")
public class CustomerDocument extends BaseModel<CustomerDocumentDto> {
    @Column(name = "file_id", nullable = false)
    private Long fileId;

    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false)
    private CustomerDocumentType customerDocumentType;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Override
    public CustomerDocumentDto toDTO() {
        return CustomerDocumentDto.builder()
                .fileId(fileId)
                .customerDocumentType(customerDocumentType)
                .customerId(customer.getId())
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "Document: " + customerDocumentType.name() + ", with file id: " + fileId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof CustomerDocument that)) return false;
        return this.getId() != null && Objects.equals(this.getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
