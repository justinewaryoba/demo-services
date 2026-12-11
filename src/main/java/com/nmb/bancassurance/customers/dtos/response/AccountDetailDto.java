package com.nmb.bancassurance.customers.dtos.response;

import lombok.*;

import java.util.Date;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AccountDetailDto {
    private Long id;
    private Long roleId;
    private String fullName;
    private String role;
    private String phoneNumber;
    private String email;
    private Date lastActivity;
    private boolean locked;
    private boolean isActive;
    private List<GroupFeature> permissions;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GroupFeature {
        private String feature;
        private List<Permission> permissions;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Permission {
        private Long id;
        private String value;
        private String name;
    }
}
