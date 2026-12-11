package com.nmb.bancassurance.customers.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "organization_reference_counters")
public class OrganizationReferenceCounter {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "organization_reference_counters_seq")
    @SequenceGenerator(name = "organization_reference_counters_seq", sequenceName = "organization_reference_counters_seq", allocationSize = 50)
    private Long id;

    @Column(name = "reference_year", nullable = false, unique = true, length = 2)
    private String referenceYear;

    @Column(name = "last_value", nullable = false)
    private Long lastValue;
}
