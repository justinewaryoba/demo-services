package com.nmb.bancassurance.customers.events.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerNHIFUpdateEvent {
    private String dob;
    private Long customerId;
    private String lastName;
    private String firstName;
    private String nationalId;
    private String middleName;

    private List<RelativeRequestDto> dependents;
}
