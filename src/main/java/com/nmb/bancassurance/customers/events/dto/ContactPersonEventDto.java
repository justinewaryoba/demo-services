package com.nmb.bancassurance.customers.events.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nmb.bancassurance.customers.models.Partner;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ContactPersonEventDto {
    private Long id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private Long roleId;

    @JsonIgnoreProperties({"accounts", "hibernateLazyInitializer", "handler"})
    private Partner partner;
}
