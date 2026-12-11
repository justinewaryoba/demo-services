package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.GroupMemberRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupLifeOnboardingRequest {

    @Valid
    @NotNull(message = "Group details are required")
    private GroupDetails group;

    @NotEmpty(message = "Group-life people cannot be empty")
    @Size(min = 5, message = "There must be at least 5 people in a group-life onboarding request")
    private List<@NotNull @Valid Person> people;

    @AssertTrue(message = "Each onboarding person must have a unique reference")
    public boolean hasUniqueReferences() {
        if (people == null) {
            return true;
        }
        Set<String> references = new HashSet<>();
        return people.stream()
                .filter(Objects::nonNull)
                .map(Person::getReference)
                .filter(reference -> reference != null && !reference.isBlank())
                .map(reference -> reference.trim().toUpperCase(Locale.ROOT))
                .allMatch(references::add);
    }

    @AssertTrue(message = "Each onboarding person must have a unique ID number")
    public boolean hasUniqueIdNumbers() {
        if (people == null) {
            return true;
        }
        Set<String> idNumbers = new HashSet<>();
        return people.stream()
                .filter(Objects::nonNull)
                .map(Person::getCustomer)
                .filter(customer -> customer != null && customer.getIdNumber() != null)
                .map(customer -> customer.getIdNumber().trim().toUpperCase(Locale.ROOT))
                .allMatch(idNumbers::add);
    }

    @AssertTrue(message = "Group-life onboarding must contain exactly one chairperson")
    public boolean hasExactlyOneChairperson() {
        if (people == null) {
            return true;
        }
        return people.stream()
                .filter(Objects::nonNull)
                .filter(person -> GroupMemberRole.CHAIRPERSON.equals(person.getRole()))
                .count() == 1;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Person {

        @NotBlank(message = "Onboarding person reference is required")
        private String reference;

        @NotNull(message = "Onboarding person role is required")
        private GroupMemberRole role;

        @Valid
        @NotNull(message = "Onboarding customer details are required")
        private CreateGroupMemberDto customer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GroupDetails {

        @NotBlank(message = "Group name must be provided")
        @Size(max = 50, message = "Group name must not exceed 50 characters")
        private String name;

        @Size(min = 3, message = "Description must be at least 3 characters")
        private String description;

        @Size(min = 2, message = "Branch Code must be at least 2 characters")
        private String branchCode;

        @Size(min = 2, max = 50, message = "Street must be between 2 and 50 characters")
        private String street;

        @NotNull(message = "District ID must be provided")
        @Min(value = 1, message = "District ID must be a positive number")
        private Long districtId;

        @Email(regexp = AppConstants.EMAIL_PATTERN, message = "Email format is invalid")
        private String email;

        @NotNull(message = "Group Phone number must be provided")
        @Pattern(regexp = AppConstants.PHONE_NUMBER_PATTERN, message = "Provide valid phone number")
        private String phoneNumber;

        public CreateGroupDto toCreateGroupDto() {
            return CreateGroupDto.builder()
                    .name(name)
                    .description(description)
                    .branchCode(branchCode)
                    .street(street)
                    .districtId(districtId)
                    .email(email)
                    .phoneNumber(phoneNumber)
                    .build();
        }
    }
}
