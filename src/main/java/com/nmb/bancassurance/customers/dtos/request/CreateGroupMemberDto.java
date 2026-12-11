package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.*;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.models.Identification;
import com.nmb.bancassurance.customers.models.PhoneNumber;
import com.nmb.bancassurance.customers.utils.FlexibleLocalDateDeserializer;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
public class CreateGroupMemberDto {
    @Email(regexp = AppConstants.EMAIL_PATTERN, message = "Provide valid member email")
    private String email;

    @NotNull(message = "Id type must be provided")
    private IdType idType;

    @NotNull(message = "Gender should be provided")
    private Gender gender;

    @Size(max = 50, message = "Address must not exceed 50 characters")
    private String address;

    @NotNull(message = "Last name must be provided")
    @Size(min = 3, max = 20, message = "Last name must be between 3 and 20 characters")
    private String lastName;

    @Size(min = 2, max = 20, message = "Middle name must be between 2 and 20 characters")
    private String middleName;

    @NotNull(message = "Id number must be provided")
    private String idNumber;

    @JsonDeserialize(using = FlexibleLocalDateDeserializer.class)
    @PastOrPresent(message = "Date of birth cannot be in the future")
    private LocalDate dateOfBirth;

    @NotNull(message = "First name must be provided")
    @Size(min = 3, max = 20, message = "First name must be between 3 and 20 characters")
    private String firstName;

    @NotNull(message = "Member Phone number must be provided")
    @Pattern(regexp = AppConstants.INTERNATIONAL_PHONE_PATTERN, message = "Provide valid member phone number")
    private String phoneNumber;

    public String getPhoneNumber() {
        return phoneNumber != null ? phoneNumber.replaceAll("\\D", "") : null;
    }

    @AssertTrue(message = "Provide valid combination of Id Type and number")
    public boolean hasValidIdPair() {
        if (idType == null || idNumber == null) return false;

        return switch (idType) {
            case NATIONAL_ID -> {
                boolean validFormat = idNumber.matches("^\\d{20}$");

                if (dateOfBirth == null) yield validFormat;

                String dateStr = dateOfBirth.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

                yield validFormat && idNumber.startsWith(dateStr);
            }
            case PASSPORT -> idNumber.matches("^[A-Z0-9]{6,25}$");
            default  -> idNumber.matches("^[A-Z0-9]{3,25}$");
        };
    }

    @AssertTrue(message = "Member should be at least 18 years old")
    public boolean hasValidAge() {
        if (dateOfBirth == null) {
            return true;
        }
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        return ChronoUnit.YEARS.between(dateOfBirth, today) >= AppConstants.ADULT_AGE;
    }

    @SuppressWarnings("java:S2143") // boundary adapter: Customer.dateOfBirth is still java.util.Date
    public Customer toMemberModel() {
        return Customer.builder()
                .gender(gender)
                .lastName(lastName)
                .firstName(firstName)
                .middleName(middleName)
                .dateOfBirth(dateOfBirth != null
                        ? java.util.Date.from(dateOfBirth.atStartOfDay(ZoneId.systemDefault()).toInstant())
                        : null)
                .isNmbCustomer(Boolean.FALSE)
                .hasCompleteKyc(Boolean.FALSE)
                .status(CustomerStatus.ACTIVE)
                .clientType(ClientType.INDIVIDUAL)
                .build();
    }

    public Identification toIdentificationModel(Customer customer) {
        return Identification.builder()
                .idType(idType)
                .idNumber(idNumber)
                .customer(customer)
                .build();
    }

    public PhoneNumber toPhoneNumberModel(Customer customer) {
        return PhoneNumber.builder()
                .customer(customer)
                .number(getPhoneNumber())
                .phoneType(PhoneType.PRIMARY)
                .build();
    }

    public String getFullName() {
        return Stream.of(firstName, middleName, lastName)
                .map(StringUtils::trimToNull)
                .filter(StringUtils::isNotBlank)
                .reduce((a, b) -> a + " " + b)
                .orElse("");
    }
}
