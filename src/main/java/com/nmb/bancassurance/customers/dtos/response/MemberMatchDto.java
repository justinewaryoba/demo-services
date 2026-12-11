package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.enumeration.IdType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberMatchDto {
    private String fullName;
    private String phoneNumber;
    private IdType idType;
    private String idNumber;
    private boolean alreadyInGroup;
}
