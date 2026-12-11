package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.models.Group;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;

import java.util.List;
import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateGroupDto {
    @NotNull(message = "Group name must be provided")
    @Size(max = 50, message = "Group name must not exceed 50 characters")
    private String name;

    @Size(min = 3, message = "Description must be at least 3 characters")
    private String description;

    @Size(min = 2, message = "Branch Code must be at least 2 characters")
    private String branchCode;

    @Size(min = 2, max = 50, message = "Street must be between 2 and 50 characters")
    private String street;

    @Min(value = 1, message = "District ID must be a positive number")
    private Long districtId;

    @Min(value = 1, message = "Ward ID must be a positive number")
    private Long wardId;

    private String email;

    @AssertTrue(message = "Email format is invalid")
    public boolean isValidEmailWhenProvided() {
        if (email == null || email.trim().isEmpty()) {
            return true;
        }
        return email.matches(AppConstants.EMAIL_PATTERN);
    }

    @NotNull(message = "Group Phone number must be provided")
    @Pattern(regexp = AppConstants.PHONE_NUMBER_PATTERN, message = "Provide valid phone number")
    private String phoneNumber;

    @Size(min = 10, max = 20, message = "Provide a valid account number")
    private String accountNumber;

    @Size(min = 3, max = 90, message = "Provide a valid account holder name")
    private String accountHolderName;

    @Valid
    private List<CreateGroupCreationMemberDto> members;

    @Valid
    private AccountRequestDto account;

    public Group toGroup() {
        return Group.builder()
                .name(name)
                .email(email)
                .street(street)
                .branchCode(branchCode)
                .description(description)
                .phoneNumber(phoneNumber)
                .build();
    }

    public AccountRequestDto toAccount() {
        if (account != null) {
            return account;
        }

        if (accountNumber != null || accountHolderName != null) {
            return AccountRequestDto.builder()
                    .accountNumber(accountNumber)
                    .accountHolderName(accountHolderName)
                    .build();
        }

        return null;
    }

    @AssertTrue(message = "Duplicate members are not allowed in the same group")
    public boolean hasNoDuplicateMembers() {
        if (CollectionUtils.isEmpty(members)) return true;

        long uniqueCount = members.stream()
                .map(CreateGroupCreationMemberDto::getIdNumber)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        long totalCount = members.stream()
                .filter(member -> member.getIdNumber() != null)
                .count();

        return uniqueCount == totalCount;
    }
}
