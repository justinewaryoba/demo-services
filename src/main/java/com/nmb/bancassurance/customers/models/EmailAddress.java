package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.EmailAddressDto;
import com.nmb.bancassurance.customers.enumeration.EmailType;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@Entity
@Table(name = "email_addresses")
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class EmailAddress extends BaseModel<EmailAddressDto> {
    @Column(name = "email", nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_type", nullable = false)
    private EmailType emailType;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    private boolean isPrimary(){
        return emailType.equals(EmailType.PRIMARY);
    }

    private boolean isSecondary(){
        return emailType.equals(EmailType.SECONDARY);
    }

    @Override
    public EmailAddressDto toDTO() {
        return EmailAddressDto.builder()
                .emailAddress(email)
                .emailType(emailType)
                .isPrimary(isPrimary())
                .isSecondary(isSecondary())
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return "";
    }
}
