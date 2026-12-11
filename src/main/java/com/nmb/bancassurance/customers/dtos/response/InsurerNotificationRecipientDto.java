package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsurerNotificationRecipientDto {
    private String userId;
    private String email;
    private String fullName;
    private String role;
    private Long roleId;
    private Long partnerId;
}
