package com.nmb.bancassurance.customers.dtos.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupMemberFilterRequestDto {

    @NotNull(message = "groupId is required")
    private Long groupId;

    private Set<Long> membersId;

    public List<Long> getMembersId() {
        if (CollectionUtils.isEmpty(membersId)) {
            return Collections.emptyList();
        }

        return membersId.stream().toList();
    }
}