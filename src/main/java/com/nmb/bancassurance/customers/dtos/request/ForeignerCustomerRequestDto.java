package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.ClientTitle;
import com.nmb.bancassurance.customers.enumeration.ForeignerCustomerStatus;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.enumeration.IdType;
import com.nmb.bancassurance.customers.enumeration.MaritalStatus;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForeignerCustomerRequestDto {
    @Valid
    @NotNull(message = "General information is required")
    private GeneralInfoDto generalInfo;

    @NotNull(message = "Physical address is required")
    private String physicalAddress;

    @JsonAlias("primaryPhoneNumber")
    @NotBlank(message = "Primary phone number is required")
    private String primaryPhone;
    private String emailAddress;

    @Valid
    @NotNull(message = "Identity is required")
    private Identity identity;

    @Positive(message = "Provide valid passport file ID")
    @NotNull(message = "Passport file is required")
    private Long passportFileId;

    @Positive(message = "Provide valid visa file ID")
    private Long visaFileId;

    @Positive(message = "Provide valid work permit file ID")
    private Long workPermitFileId;

    private String localContactName;
    private String localContactPhone;
    @Positive(message = "Provide valid local sponsor details file ID")
    private Long localSponsorDetailsFileId;
    private String durationOfStay;
    private ForeignerCustomerStatus foreignerStatus;

    @JsonAlias("idType")
    private IdType identityTypeAlias;

    @JsonAlias("idNumber")
    private String identityNumberAlias;

    public Identity getIdentity() {
        if (identity == null && identityTypeAlias != null && identityNumberAlias != null) {
            identity = Identity.builder()
                    .idType(identityTypeAlias)
                    .idNumber(identityNumberAlias)
                    .build();
        }
        return identity;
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

        @Size(max = 20, message = "Occupation must be less than 20 characters")
        private String occupation;

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        @JsonDeserialize(using = FlexibleDateDeserializer.class)
        private Date dateOfBirth;

        @NotNull(message = "Gender is required")
        @ValidEnum(enumClass = Gender.class, message = "Invalid gender")
        private Gender gender;

        @NotNull(message = "Marital status is required")
        @ValidEnum(enumClass = MaritalStatus.class, message = "Invalid marital status")
        private MaritalStatus maritalStatus;

        @NotBlank(message = "Nationality is required")
        private String nationality;

        @AssertTrue(message = "Foreigner customer should be at least 3 years old")
        public boolean hasValidAge() {
            int age = DateFormatter.calculateAgeFromDate(dateOfBirth);
            return age >= AppConstants.FOREIGNER_MIN_AGE;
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
    }
}
