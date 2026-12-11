package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsurerContactPersonDetailDto {
    private Long id;
    private String fullName;
    private Long authId;
    private Long roleId;
    private String role;
    private String phoneNumber;
    private String email;
    private String lastActivity;
    private String status;
    private List<?> permissions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Permission {
        private Long id;
        private String value;
        private String name;
    }
}
