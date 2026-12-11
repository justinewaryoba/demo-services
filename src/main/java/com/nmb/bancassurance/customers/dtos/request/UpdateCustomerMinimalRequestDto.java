package com.nmb.bancassurance.customers.dtos.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nmb.bancassurance.customers.annotations.ValidEnum;
import com.nmb.bancassurance.customers.constants.AppConstants;
import com.nmb.bancassurance.customers.enumeration.Gender;
import com.nmb.bancassurance.customers.utils.DateFormatter;
import com.nmb.bancassurance.customers.utils.FlexibleDateDeserializer;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCustomerMinimalRequestDto {

    @Size(min = 2, max = 15, message = "First name must be between 2 and 15 characters")
    private String firstName;

    @Size(max = 15, message = "Middle name must not exceed 15 characters")
    private String middleName;

    @Size(min = 2, max = 15, message = "Last name must be between 2 and 15 characters")
    private String lastName;

    @Past(message = "Date of birth must be in the past")
    @JsonDeserialize(using = FlexibleDateDeserializer.class)
    private Date dateOfBirth;

    @ValidEnum(enumClass = Gender.class, message = "Invalid gender")
    private Gender gender;

    @AssertTrue(message = "Customer should be at least 18 years old")
    public boolean hasValidAge() {
        if (dateOfBirth == null) return true;
        return DateFormatter.calculateAgeFromDate(dateOfBirth) >= AppConstants.ADULT_AGE;
    }
}
