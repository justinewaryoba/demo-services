package com.nmb.bancassurance.customers.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nmb.bancassurance.customers.dtos.ContactPersonDto;
import com.nmb.bancassurance.customers.enumeration.ContactPersonStatus;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "contact_persons")
@EqualsAndHashCode(callSuper = true)
public class ContactPerson extends BaseModel<ContactPersonDto> {
    @Column(name = "fullName", nullable = false)
    private String fullName;

    @Column(name = "email")
    private String email;

    @Column(name = "phone", nullable = false)
    private String phone;

    @ManyToOne
    @JoinColumn(name = "partner_id")
    @JsonIgnoreProperties({"accounts", "hibernateLazyInitializer", "handler"})
    private Partner partner;

    @OneToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Transient
    private String status = ContactPersonStatus.ACTIVE.name();

    @Transient
    private String role;

    @Override
    public ContactPersonDto toDTO() {
        return ContactPersonDto.builder()
            .id(getId())
            .fullName(fullName)
            .email(email)
            .phone(phone)
            .role(role)
            .status(status)
            .createdAt(DateFormatter.formatToDateTime(getCreatedAt()))
            .partner(ContactPersonDto.PartnerDto.builder().id(partner.getId()).name(partner.getName()).logoUrl(partner.getLogoUrl()).build())
            .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return String.format("Contact Person: %s, Email: %s, Phone: %s", fullName, email, phone);
    }
}
