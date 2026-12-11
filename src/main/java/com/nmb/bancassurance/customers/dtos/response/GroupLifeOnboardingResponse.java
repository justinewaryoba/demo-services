package com.nmb.bancassurance.customers.dtos.response;

import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupLifeOnboardingResponse {
    private Long groupId;
    private List<Person> people;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Person {
        private String reference;
        private Long customerId;
        private GroupMemberRole role;
    }
}
