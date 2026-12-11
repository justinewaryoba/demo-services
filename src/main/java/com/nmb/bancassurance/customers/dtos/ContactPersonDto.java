package com.nmb.bancassurance.customers.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactPersonDto {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    @Builder.Default
    private String role = "Admin";
    private PartnerDto partner;
    private String status;
    private String createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartnerDto {
        private Long id;
        private String name;
        private String logoUrl;
    }
}
