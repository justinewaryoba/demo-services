package com.nmb.bancassurance.customers.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckMemberResponseDto {
    private boolean phoneMatch;
    private boolean idMatch;
    private Boolean isSamePerson;
    private MemberMatchDto phoneMember;
    private MemberMatchDto idMember;
}
