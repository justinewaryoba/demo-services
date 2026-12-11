package com.nmb.bancassurance.customers.dtos.organization;

import com.nmb.bancassurance.customers.enumeration.OrganizationRole;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.EmailAddress;
import com.nmb.bancassurance.customers.models.PhoneNumber;
import com.nmb.bancassurance.customers.models.OrganizationMember;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import static com.nmb.bancassurance.customers.utils.DateFormatter.formatToDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMemberDto {
    private Long id;
    private Long orgId;
    private Long memberId;
    private String fullName;
    private String gender;
    private String customerNumber;
    private String phoneNumber;
    private String primaryEmail;
    private OrganizationRole role;
    private String status;
    private String joinedAt;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static OrganizationMemberDto from(OrganizationMember member, String customerStatus) {
        Customer customer = member.getCustomer();
        String phoneNumber = Optional.ofNullable(customer.getPhoneNumbers()).orElse(List.of()).stream()
                .map(PhoneNumber::getNumber)
                .filter(v -> v != null && !v.isBlank())
                .findFirst()
                .orElse(null);

        String primaryEmail = Optional.ofNullable(customer.getEmailAddresses()).orElse(List.of()).stream()
                .filter(e -> e.getEmailType() == com.nmb.bancassurance.customers.enumeration.EmailType.PRIMARY)
                .map(EmailAddress::getEmail)
                .filter(v -> v != null && !v.isBlank())
                .findFirst()
                .orElse(null);

        return OrganizationMemberDto.builder()
                .id(member.getId())
                .orgId(member.getOrganization().getId())
                .memberId(customer.getId())
                .fullName(customer.getFullName())
                .gender(customer.getGender() != null ? customer.getGender().name() : null)
                .customerNumber(customer.getUserNumber())
                .phoneNumber(phoneNumber)
                .primaryEmail(primaryEmail)
                .role(member.getRole())
                .status(customerStatus)
                .joinedAt(member.getCreatedAt() != null ? formatToDate(member.getCreatedAt()) : null)
                .build();
    }
}
