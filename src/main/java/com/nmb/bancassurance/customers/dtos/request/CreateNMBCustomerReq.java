package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.models.*;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.stream.Stream;

import static com.nmb.bancassurance.customers.constants.AppConstants.PHONE_NUMBER_PATTERN;

@Data
@Valid
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
public class CreateNMBCustomerReq {
    @Size(max = 10, message = "Client title must be less than 10 characters")
    private String clientTitle;

    @NotBlank(message = "First name cannot be blank")
    @Size(min = 1, max = 255, message = "First name must be between 1 and 255 characters")
    private String firstName;

    @Size(min = 1, max = 255, message = "Middle name must be between 1 and 255 characters")
    private String middleName;

    @NotBlank(message = "Last name cannot be blank")
    @Size(min = 1, max = 255, message = "Last name must be between 1 and 255 characters")
    private String lastName;

    @Size(max = 20, message = "Occupation must be less than 20 characters")
    private String occupation;

    @Past(message = "Date of birth must be in the past")
    @JsonDeserialize(using = FlexibleDateDeserializer.class)
    private Date dateOfBirth;

    @Size(max = 10, message = "Gender must be less than 10 characters")
    private String gender;

    @Size(max = 20, message = "Marital status must be less than 20 characters")
    private String maritalStatus;

    @Size(max = 20, message = "Nationality must be less than 20 characters")
    private String nationality;

    @Size(max = 50, message = "Place of birth must be less than 50 characters")
    private String placeOfBirth;

    @Size(max = 15, message = "Disability Status is required")
    private String disabilityStatus;

    @Size(max = 15, message = "Client Sub-class is required")
    private String clientSubClass;

    @Size(max = 20, message = "Related part is required")
    private String relatedPartyAndRelationship;

    // Additional fields can be added here as needed
    @Size(max = 30, message = "Ward must be less than 30 characters")
    private String ward;

    @Size(max = 30, message = "Street must be less than 30 characters")
    private String street;

    @Size(max = 20, message = "Postal Address must be less than 20 characters")
    private String postalAddress;

    @Size(max = 20, message = "House number must be less than 20 characters")
    private String houseNumber;

    // Contact Information
    @Email(message = "Invalid Email Address format")
    private String primaryEmail;

    @Email(message = "Invalid Email Address format")
    private String secondaryEmail;

    @Email(message = "Invalid Email Address format")
    private String tertiaryEmail;

    @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid primary phone number format")
    private String primaryPhone;

    @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid secondary phone number format")
    private String secondaryPhone;

    @Pattern(regexp = PHONE_NUMBER_PATTERN, message = "Invalid Tertiary phone number format")
    private String tertiaryPhone;

    @ValidEnum(enumClass = IdType.class, message = "Invalid identity type")
    private IdType idType;

    @Size(max = 100, message = "Identity number can not be more than 100 characters")
    private String idNumber;

    @Size(max = 20, message = "Employer name must be less than 20 characters")
    private String employerName;

    @Size(max = 25, message = "Employer contact must be less than 25 characters")
    private String employerContact;

    @ValidEnum(enumClass = EmploymentStatus.class, message = "Invalid employment status")
    private EmploymentStatus employmentStatus;

    @Size(max = 20, message = "Employment duration must be less than 20 characters")
    private String employmentDuration;

    @Size(min = 5, max = 20, message = "Account number must be between 5 and 20 characters")
    private String accountNumber;

    private String accountClass;

    private CurrencyType accountCurrency;

    private Language language;

    private ClientType clientType;

    @AssertTrue(message = "Duplicate phone numbers are not allowed")
    public boolean hasNoDuplicatePhoneNumbers() {
        return validateDuplicate(primaryPhone, secondaryPhone, tertiaryPhone);
    }

    @AssertTrue(message = "Account currency must be provided when account number is provided")
    public boolean hasAccountCurrency() {
        return accountCurrency != null || accountNumber == null;
    }

    @AssertTrue(message = "idType and idNumber must both be null or both be provided; idNumber must not be blank and must match idType")
    public boolean hasValidIdentityPair() {
        if (idType == null && idNumber == null) {
            return true;
        }

        if (idType == null || idNumber == null) {
            return false;
        }

        String normalizedIdNumber = idNumber.trim();
        if (normalizedIdNumber.isEmpty()) {
            return false;
        }

        return switch (idType) {
            case NATIONAL_ID -> normalizedIdNumber.matches("\\d{20}");
            case PASSPORT -> normalizedIdNumber.matches("[A-Z]{0,5}\\d{5,10}");
            case VOTER_ID -> normalizedIdNumber.matches("[A-Za-z0-9]{10,15}");
            case DRIVERS_LICENSE -> normalizedIdNumber.matches("[A-Za-z0-9]{8,12}");
            default -> true;
        };
    }

    private Language getLanguage() {
        return language != null ? language : Language.SWAHILI;
    }

    private ClientType getClientType() {
        return clientType != null ? clientType : ClientType.INDIVIDUAL;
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

    public Customer toCustomerModal() {
        return Customer.builder()
                .lastName(lastName)
                .firstName(firstName)
                .middleName(middleName)
                .language(getLanguage())
                .status(CustomerStatus.PENDING)
                .clientType(getClientType())
                .hasCompleteKyc(Boolean.FALSE)
                .dateOfBirth(dateOfBirth)
                .hasCompleteKyc(Boolean.FALSE)
                .disabilityStatus(disabilityStatus)
                .gender(Gender.fromString(gender))
                .maritalStatus(MaritalStatus.fromString(maritalStatus))
                .relatedPartyAndRelationship(relatedPartyAndRelationship)
                .placeOfBirth(placeOfBirth)
                .clientTitle(ClientTitle.fromString(clientTitle))
                .build();
    }

    public PhoneNumber toPrimaryPhoneNumber() {
        if (primaryPhone == null || primaryPhone.trim().isEmpty()) {
            return null;
        }

        String cleanedNumber = primaryPhone.replaceAll("\\D", "");

        return PhoneNumber.builder()
                .number(cleanedNumber)
                .phoneType(PhoneType.PRIMARY)
                .build();
    }

    public Address toPrimaryAddress() {
        if (street == null && houseNumber == null && postalAddress == null) { return null; }
        return Address.builder()
                .street(street)
                .houseNumber(houseNumber)
                .postalAddress(postalAddress)
                .addressType(AddressType.PRIMARY)
                .build();
    }

    public EmploymentInfo toEmploymentInfo() {
        if (employerName == null && employerContact == null && employmentDuration == null && employmentStatus == null) { return null; }
        return EmploymentInfo.builder()
                .employerContact(employerContact)
                .employerName(employerName)
                .employmentDuration(employmentDuration)
                .employmentStatus(employmentStatus)
                .build();
    }

    public Identification toIdentification() {
        String normalizedIdNumber = getIdNumber();
        if (normalizedIdNumber == null || idType == null) {
            return null;
        }
        return Identification.builder()
                .idNumber(normalizedIdNumber)
                .idType(idType)
                .build();
    }

    public String getIdNumber() {
        return idNumber == null ? null : idNumber.trim();
    }

    public Account toCustomerAccount() {
        if (accountNumber == null || accountCurrency == null) { return null; }

        return Account.builder()
                .accountClass(accountClass)
                .accountNumber(accountNumber)
                .currencyType(accountCurrency)
                .accountType(AccountType.PERSONAL)
                .bankName("NMB")
                .build();
    }
}
