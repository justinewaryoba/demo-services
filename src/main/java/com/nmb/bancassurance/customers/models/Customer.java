package com.nmb.bancassurance.customers.models;

import com.nmb.bancassurance.customers.dtos.CustomerDTO;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.shared.models.BaseUserModel;
import jakarta.persistence.*;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.annotations.BatchSize;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "customers")
@EqualsAndHashCode(callSuper = true)
public class Customer extends BaseUserModel<CustomerDTO> {
    @Enumerated(EnumType.STRING)
    @Column(name = "client_type", nullable = false)
    private ClientType clientType;

    @Column(name = "organization_name")
    private String organizationName;

    @Column(name = "client_title")
    @Enumerated(EnumType.STRING)
    private ClientTitle clientTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false)
    private Language language;

    @Column(name = "branch_code")
    private String branchCode;

    @Column(name = "id_pdf_url")
    private String idPdfUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nationality_id")
    private Nationality nationality;

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status")
    private MaritalStatus maritalStatus;

    @Column(name = "disability_status")
    private String disabilityStatus;

    @Column(name = "image_url")
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private CustomerStatus status;

    @Column(name = "is_nmb_customer", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isNmbCustomer;

    @Column(name = "gender")
    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Column(name = "related_party_and_relationship")
    private String relatedPartyAndRelationship;

    @Column(name = "date_of_birth")
    private Date dateOfBirth;

    @Column(name = "user_number", unique = true, insertable = false, updatable = false)
    private String userNumber;

    @Column(name = "username", unique = true, nullable = false)
    private String username;

    @Column(name = "place_of_birth")
    private String placeOfBirth;

    @Column(name = "has_complete_kyc", columnDefinition = "BOOLEAN DEFAULT FALSE")
    @Builder.Default
    private Boolean hasCompleteKyc = Boolean.FALSE;

    @Column(name = "is_vat_exempted")
    @Builder.Default
    private Boolean isVATExempted = false;

    @Column(name = "is_foreigner", nullable = false)
    @Builder.Default
    private Boolean isForeigner = Boolean.FALSE;

    @Column(name = "is_deceased", nullable = false)
    @Builder.Default
    private Boolean isDeceased = Boolean.FALSE;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "pipeline_creation_run_id")
    private UUID pipelineCreationRunId;

    @Embedded
    @AttributeOverride(name = "fullName", column = @Column(name = "created_by_full_name"))
    @AttributeOverride(name = "username", column = @Column(name = "created_by_username"))
    @AttributeOverride(name = "businessUnitName", column = @Column(name = "created_by_business_unit_name"))
    private Actor createdBy;

    @OneToOne(mappedBy = "customer", cascade = CascadeType.ALL)
    private EmploymentInfo employmentInfo;

    @BatchSize(size = 25)
    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PhoneNumber> phoneNumbers;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Address> addresses;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<EmailAddress> emailAddresses;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Account> accounts;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Identification> identifications;

    @OneToOne(mappedBy = "customer", cascade = CascadeType.ALL)
    private ContactPerson contactPerson;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL)
    private List<CustomerDocument> customerDocuments;

    @Override
    public String getFullName() {
        return Stream.of(getFirstName(), getMiddleName(), getLastName())
                .map(StringUtils::trimToNull)
                .filter(StringUtils::isNotBlank)
                .reduce((a, b) -> a + " " + b)
                .orElse(null);
    }

    public String getUpdatedBy() {
        if (updatedBy == null) {
            return createdBy != null ? createdBy.getUsername() : null;
        }

        return updatedBy;
    }

    public String getFormattedUpdatedAt() {
        return getUpdatedBy() != null && getUpdatedAt() != null
                ? DateFormatter.formatToDateTime(getUpdatedAt())
                : null;
    }

    public boolean hasCompleteKyc() {
        return Boolean.TRUE.equals(hasCompleteKyc) && CustomerStatus.ACTIVE.equals(status);
    }

    public boolean isForeigner() {
        return Boolean.TRUE.equals(isForeigner);
    }

    public boolean wasCreatedByPipelineRun(UUID pipelineRunId) {
        return pipelineRunId != null && pipelineRunId.equals(pipelineCreationRunId);
    }

    public boolean isDeceased() {
        return Boolean.TRUE.equals(isDeceased);
    }

    @Override
    public CustomerDTO toDTO() {

        return CustomerDTO.builder()
                .id(getId())
                .customerId(userNumber)
                .lastName(getLastName())
                .fullName(getFullName())
                .isVATExempted(isVATExempted)
                .organizationName(organizationName)
                .firstName(getFirstName())
                .language(language)
                .updatedBy(getUpdatedBy())
                .updatedAt(getFormattedUpdatedAt())
                .middleName(getMiddleName())
                .gender(gender != null ? gender.name() : null)
                .dateOfBirth(dateOfBirth != null ? DateFormatter.formatToDateTime(dateOfBirth) : null)
                .hasIncompleteKyc(!hasCompleteKyc())
                .lastName(getLastName())
                .status(status)
                .totalPolicies(0L)
                .clientType(clientType)
                .imageUrl(imageUrl)
                .deceased(isDeceased())
                .build();
    }

    @Override
    public String toAuditTrailDetail() {
        return this.toAuditBody();
    }

    @Data
    @Builder
    @Embeddable
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Actor {
        private String fullName;
        private String username;
        private String businessUnitName;
    }
}
