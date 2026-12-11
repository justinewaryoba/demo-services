package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.utils.FlexibleLocalDateDeserializer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static com.nmb.bancassurance.customers.constants.AppConstants.PHONE_NUMBER_PATTERN;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
public class  CustomerRequestDto {
    @Valid
    @NotNull(message = "General information is required")
    private GeneralInfoDto generalInfo;

    @Valid
    @NotNull(message = "Additional information is required")
    private AdditionalInfoDto additionalInfo;

    @Valid
    @NotNull(message = "Residential address is required")
    private ResidentialAddressDto residentialAddress;

    @Valid
    @NotNull(message = "Contact information is required")
    private ContactInfoDto contactInfo;

    @Valid
    @NotNull(message = "Accounts key is required")
    private List<AccountRequestDto> accounts;

    private EmploymentInfoData employmentInfo;

    @Valid
    @NotEmpty(message = "At least one identity is required")
    private List<Identity> identities;

    @Positive(message = "Provide valid file ID")
    private Long fileId;

    @Positive(message = "Provide valid vat exemption file ID")
    private Long vatExemptionFileId;

    @Positive(message = "Provide valid profile image ID")
    private Long profileImageId;

    @Size(min = 2, max = 4, message = "Branch code must be between 2 and 4 characters")
    private String branchCode;

    private Language language;

    public Customer toCustomer() {
        return Customer.builder()
                .clientTitle(generalInfo.clientTitle)
                .dateOfBirth(toDate(generalInfo.dateOfBirth))
                .gender(generalInfo.gender)
                .clientType(ClientType.INDIVIDUAL)
                .status(CustomerStatus.ACTIVE)
                .firstName(generalInfo.firstName)
                .middleName(generalInfo.middleName)
                .isNmbCustomer(Boolean.TRUE)
                .hasCompleteKyc(Boolean.TRUE)
                .branchCode(branchCode)
                .language(getLanguage())
                .lastName(generalInfo.lastName)
                .placeOfBirth(additionalInfo.getPlaceOfBirth())
                .maritalStatus(generalInfo.maritalStatus)
                .disabilityStatus(additionalInfo.disabilityStatus)
                .relatedPartyAndRelationship(additionalInfo.relatedPartyAndRelationship)
                .build();
    }

    @SuppressWarnings("java:S2143") // boundary adapter: Customer.dateOfBirth is still java.util.Date
    private Date toDate(LocalDate localDate) {
        return localDate != null
                ? Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
                : null;
    }

    private Language getLanguage() {
        return language != null ? language : Language.SWAHILI;
    }

    public EmploymentInfo toEmploymentInfo() {
        if (employmentInfo == null) {
            return null;
        }

        return EmploymentInfo.builder()
                .occupation(employmentInfo.getOccupation())
                .employerName(employmentInfo.getEmployerName())
                .employerContact(employmentInfo.getEmployerContact())
                .employmentStatus(employmentInfo.getEmploymentStatus())
                .employmentDuration(employmentInfo.getEmploymentDuration())
                .build();
    }

    public Address toPrimaryAddress() {
        return Address.builder()
                .street(residentialAddress.street)
                .houseNumber(residentialAddress.houseNumber)
                .postalAddress(residentialAddress.postalAddress)
                .addressType(AddressType.PRIMARY)
                .build();
    }

    public PhoneNumber toPrimaryPhoneNumber() {
        return PhoneNumber.builder()
                .number(contactInfo.getPrimaryPhone().trim().replaceAll("\\D", ""))
                .phoneType(PhoneType.PRIMARY)
                .customer(toCustomer())
                .build();
    }

    @AssertTrue(message = "Identities must have unique ID numbers")
    public boolean hasNoDuplicateIdentities() {
        return identities.stream()
                .map(Identity::getIdNumber)
                .distinct()
                .count() == identities.size();
    }

    @AssertTrue(message = "Accounts must have unique account numbers")
    public boolean hasNoDuplicateAccounts() {
        return accounts != null && accounts.stream()
                .map(AccountRequestDto::getAccountNumber)
                .distinct()
                .count() == accounts.size();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeneralInfoDto {
        @NotNull(message = "Client title is required")
        @ValidEnum(enumClass = ClientTitle.class, message = "Invalid client title")
        private ClientTitle clientTitle;

        @NotBlank(message = "First name is required")
        @Size(min = 2, max = 15, message = "First name must be between 2 and 15 characters")
        private String firstName;

        @Size(max = 15, message = "Middle name must not exceed 15 characters")
        private String middleName;

        @NotBlank(message = "Last name is required")
        @Size(min = 2, max = 15, message = "Last name must be between 2 and 15 characters")
        private String lastName;

        @Size(max = 20, message = "Occupation must be less than 50 characters")
        private String occupation;

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        @JsonDeserialize(using = FlexibleLocalDateDeserializer.class)
        private LocalDate dateOfBirth;

        @NotNull(message = "Gender is required")
        @ValidEnum(enumClass = Gender.class, message = "Invalid gender")
        private Gender gender;

        @NotNull(message = "Marital status is required")
        @ValidEnum(enumClass = MaritalStatus.class, message = "Invalid marital status")
        private MaritalStatus maritalStatus;

        @NotNull(message = "Nationality is required")
        @Positive( message = "Provide valid Nationality")
        private Long nationality;

        @AssertTrue(message = "Customer should be at least 18 years old")
        public boolean hasValidAge(){
            return dateOfBirth != null
                    && ChronoUnit.YEARS.between(dateOfBirth, LocalDate.now(ZoneId.systemDefault())) >= AppConstants.ADULT_AGE;
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdditionalInfoDto {
        @NotNull(message = "Place of Birth is required")
        private String placeOfBirth;

        @NotBlank(message = "Disability Status is required")
        private String disabilityStatus;

        @NotBlank(message = "Client Sub-class is required")
        private String clientSubClass;

        @NotBlank(message = "Related part is required")
        private String relatedPartyAndRelationship;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResidentialAddressDto {
        @NotNull(message = "Ward is required")
        @Positive(message = "Ward ID must be less than 100 characters")
        private Long wardId;

        @NotBlank(message = "Street is required")
        private String street;

        @NotBlank(message = "Postal Address is required")
        @Size(min = 3, max = 20, message = "Postal Address must be between 3 and 20 characters")
        private String postalAddress;

        @Size(min = 2, max = 50, message = "House number must be between 2 and 50 characters")
        private String houseNumber;

        public Address toAddress() {
            return Address.builder()
                    .street(street)
                    .houseNumber(houseNumber)
                    .postalAddress(postalAddress)
                    .addressType(AddressType.PRIMARY)
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactInfoDto {
        @Email(message = "Invalid Email Address format")
        private String primaryEmail;
        @Email(message = "Invalid Email Address format")
        private String secondaryEmail;
        @Email(message = "Invalid Email Address format")
        private String tertiaryEmail;

        @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid primary phone number format")
        @NotNull(message = "Primary phone number is required")
        private String primaryPhone;
        @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid secondary phone number format")
        private String secondaryPhone;
        @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid Tertiary phone number format")
        private String tertiaryPhone;

        @AssertTrue(message = "Duplicate phone numbers are not allowed")
        public boolean hasNoDuplicatePhoneNumbers() {
            return validateDuplicate(primaryPhone, secondaryPhone, tertiaryPhone);
        }

        @AssertTrue(message = "Duplicate emails are not allowed")
        public boolean hasNoDuplicateEmails() {
            return validateDuplicate(primaryEmail, secondaryEmail, tertiaryEmail);
        }

        private boolean validateDuplicate(String... properties) {
            return Stream.of(properties)
                    .filter(s -> s != null && !s.trim().isEmpty())
                    .map(String::trim)
                    .distinct()
                    .count() == Stream.of(properties)
                    .filter(s -> s != null && !s.trim().isEmpty())
                    .count();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Identity {
        @NotNull(message = "Identity type is required")
        @ValidEnum(enumClass = IdType.class, message = "Invalid identity type")
        private IdType idType;

        @NotBlank(message = "Identity number is required")
        @Size(max = 25, message = "Identity number can not be more than 25 characters")
        private String idNumber;

        @AssertTrue(message = "Invalid idNumber format for the given idType")
        public boolean isValid() {
            if (idType == null || idNumber == null || idNumber.isEmpty()) {
                return false;
            }

            return switch (idType) {
                case NATIONAL_ID -> idNumber.matches("\\d{20}");
                case VOTER_ID -> idNumber.matches("[A-Za-z0-9]{10,15}");
                case PASSPORT -> idNumber.matches("[A-Z]{2,5}\\d{5,10}");
                case DRIVERS_LICENSE -> idNumber.matches("[A-Za-z0-9]{8,12}");
                default -> idNumber.matches("[A-Za-z0-9]{1,25}");
            };
        }

        public Identification toIdentification(Customer customer) {
            return Identification.builder()
                    .idType(idType)
                    .idUrl(customer.getIdPdfUrl())
                    .idNumber(idNumber.trim().replaceAll("\\s+", ""))
                    .customer(customer)
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    private static class EmploymentInfoData {
        @Size(max = 15, message = "Occupation must be less than 50 characters")
        private String occupation;
        @Size(max = 20, message = "Employer name must be less than 20 characters")
        private String employerName;
        @Size(max = 15, message = "Employer contact must be less than 15 characters")
        private String employerContact;
        @ValidEnum(enumClass = EmploymentStatus.class, message = "Invalid employment status")
        private EmploymentStatus employmentStatus;
        @Size(max = 20, message = "Employment duration must be less than 20 characters")
        private String employmentDuration;

        @AssertTrue(message = "Employer name and contact are required when employment status is EMPLOYED")
        public boolean validEmploymentInfo() {
            if (employmentStatus != null && employmentStatus.equals(EmploymentStatus.EMPLOYED)) {
                return employerName != null && !employerName.trim().isEmpty()
                    && employerContact != null && !employerContact.trim().isEmpty()
                    && occupation != null && !occupation.trim().isEmpty();
            }
            return true;
        }
    }
}
