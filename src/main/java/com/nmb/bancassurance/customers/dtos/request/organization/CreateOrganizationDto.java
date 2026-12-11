package com.nmb.bancassurance.customers.dtos.request.organization;

import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.dtos.request.CustomerRequestDto;
import com.nmb.bancassurance.customers.utils.FlexibleLocalDateDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDate;
import java.util.stream.Collectors;

import static com.nmb.bancassurance.customers.constants.AppConstants.EMAIL_PATTERN;
import static com.nmb.bancassurance.customers.constants.AppConstants.PHONE_NUMBER_PATTERN;
import static com.nmb.bancassurance.customers.constants.AppConstants.TIN_PATTERN;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrganizationDto {
    @Size(max = 200, message = "Organization name must not exceed 200 characters")
    private String organizationName;

    @Size(max = 150, message = "Registration number must not exceed 150 characters")
    private String registrationNumber;

    @Size(max = 50, message = "TIN number must not exceed 50 characters")
    @Pattern(regexp = TIN_PATTERN, message = "TIN number must be exactly 9 digits")
    private String tinNumber;

    @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Provide valid phone number")
    private String phoneNumber;

    @Pattern(regexp = EMAIL_PATTERN, message = "Provide valid email")
    private String email;

    @Pattern(regexp = EMAIL_PATTERN, message = "Provide valid contact person email")
    private String contactPersonEmail;

    @Size(max = 255, message = "Address must not exceed 255 characters")
    private String address;

    @Valid
    private AccountRequestDto account;

    @Valid
    private List<CreateOrganizationMemberDto> members;

    @Valid
    private List<AccountRequestDto> accounts;
    @Valid
    private CustomerRequestDto.ContactInfoDto contactInfo;
    @Valid
    private List<CustomerRequestDto.Identity> identities;
    @Valid
    private CustomerRequestDto.ResidentialAddressDto residentialAddress;
    @Valid
    private OrganizationInfoDto organizationInfo;
    private Boolean isVATExempted;
    private String branchCode;

    @AssertTrue(message = "Organization name must be provided")
    public boolean hasOrganizationName() {
        return StringUtils.isNotBlank(resolveOrganizationName());
    }

    public String resolveOrganizationName() {
        if (StringUtils.isNotBlank(organizationName)) return organizationName;
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getOrganizationName()) : null;
    }

    public String resolveName() {
        return resolveOrganizationName();
    }

    public String resolveRegistrationNumber() {
        if (StringUtils.isNotBlank(registrationNumber)) return registrationNumber;
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getRegistrationNumber()) : null;
    }

    public String resolveTinNumber() {
        if (StringUtils.isNotBlank(tinNumber)) return tinNumber;
        return OptionalCompat.firstIdentityValue(identities, "TIN");
    }

    public String resolveVrnNumber() {
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getVrnNumber()) : null;
    }

    public String resolvePhoneNumber() {
        if (StringUtils.isNotBlank(phoneNumber)) return phoneNumber;
        return contactInfo != null ? StringUtils.trimToNull(contactInfo.getPrimaryPhone()) : null;
    }

    public String resolveEmail() {
        if (StringUtils.isNotBlank(email)) return email;
        return contactInfo != null ? StringUtils.trimToNull(contactInfo.getPrimaryEmail()) : null;
    }

    public String resolveAddress() {
        if (StringUtils.isNotBlank(address)) return address;
        return residentialAddress != null ? StringUtils.trimToNull(residentialAddress.getStreet()) : null;
    }

    public String resolveHouseNumber() {
        return residentialAddress != null ? StringUtils.trimToNull(residentialAddress.getHouseNumber()) : null;
    }

    public String resolvePostalAddress() {
        return residentialAddress != null ? StringUtils.trimToNull(residentialAddress.getPostalAddress()) : null;
    }

    public Long resolveWardId() {
        return residentialAddress != null ? residentialAddress.getWardId() : null;
    }

    public AccountRequestDto resolveAccount() {
        if (account != null) return account;
        if (accounts != null && !accounts.isEmpty()) return accounts.get(0);
        return null;
    }

    public List<CreateOrganizationMemberDto> resolveMembers() {
        return members != null ? members : Collections.emptyList();
    }

    public String resolveBusinessType() {
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getBusinessType()) : null;
    }

    public String resolveContactPersonFullName() {
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getContactPersonFullName()) : null;
    }

    public String resolveContactPersonPhone() {
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getContactPersonPhone()) : null;
    }

    public String resolveContactPersonEmail() {
        if (StringUtils.isNotBlank(contactPersonEmail)) return contactPersonEmail;
        return organizationInfo != null ? StringUtils.trimToNull(organizationInfo.getContactPersonEmail()) : null;
    }

    public Long resolveCountryOfRegistrationId() {
        return organizationInfo != null ? organizationInfo.getCountryOfRegistration() : null;
    }

    public LocalDate resolveRegistrationDate() {
        return organizationInfo != null ? organizationInfo.getRegistrationDate() : null;
    }

    @AssertTrue(message = "Identities must be unique by Id Type and Id Number")
    public boolean hasNoDuplicateIdentities() {
        if (identities == null) {
            return true;
        }

        Set<String> uniqueIdentityKeys = identities.stream()
                .filter(Objects::nonNull)
                .filter(identity -> identity.getIdType() != null && StringUtils.isNotBlank(identity.getIdNumber()))
                .map(identity -> identity.getIdType().name() + ":" + normalizeIdentityValue(identity.getIdNumber()))
                .collect(Collectors.toSet());

        long populatedIdentityCount = identities.stream()
                .filter(Objects::nonNull)
                .filter(identity -> identity.getIdType() != null && StringUtils.isNotBlank(identity.getIdNumber()))
                .count();

        return uniqueIdentityKeys.size() == populatedIdentityCount;
    }

    @AssertTrue(message = "TIN number must match the TIN identity when both are provided")
    public boolean hasConsistentTinIdentity() {
        String resolvedTin = resolveTinNumber();
        if (StringUtils.isBlank(resolvedTin) || identities == null) {
            return true;
        }

        return identities.stream()
                .filter(Objects::nonNull)
                .filter(identity -> identity.getIdType() == com.nmb.bancassurance.customers.enumeration.IdType.TIN)
                .map(CustomerRequestDto.Identity::getIdNumber)
                .filter(StringUtils::isNotBlank)
                .map(CreateOrganizationDto::normalizeIdentityValue)
                .allMatch(normalizedTin -> normalizedTin.equals(normalizeIdentityValue(resolvedTin)));
    }

    private static String normalizeIdentityValue(String value) {
        return StringUtils.trimToEmpty(value).toUpperCase(Locale.ROOT);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrganizationInfoDto {
        private String businessType;
        private String contactPersonFullName;
        private String contactPersonPhone;
        private String contactPersonEmail;
        private Long countryOfRegistration;
        private String organizationName;
        @JsonDeserialize(using = FlexibleLocalDateDeserializer.class)
        private LocalDate registrationDate;
        private String registrationNumber;
        private String vrnNumber;
    }

    private static class OptionalCompat {
        static String firstIdentityValue(List<CustomerRequestDto.Identity> ids, String typeName) {
            if (ids == null) return null;
            for (CustomerRequestDto.Identity id : ids) {
                if (id != null && id.getIdType() != null && typeName.equalsIgnoreCase(id.getIdType().name())) {
                    return StringUtils.trimToNull(id.getIdNumber());
                }
            }
            return null;
        }
    }
}
