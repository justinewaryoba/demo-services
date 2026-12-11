package com.nmb.bancassurance.customers.annotations;

import com.nmb.bancassurance.customers.enumeration.EnumValidatorConstraint;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumValidatorConstraint.class)
@Documented
@SuppressWarnings("rawtypes")
public @interface ValidEnum {
    String message() default "Invalid value. Must be one of: {validValues}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    Class<? extends Enum> enumClass();
}
