package com.nmb.bancassurance.customers.enumeration;

import com.nmb.bancassurance.customers.annotations.ValidEnum;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Set;
import java.util.stream.Collectors;

@SuppressWarnings({ "rawtypes" })
public class EnumValidatorConstraint implements ConstraintValidator<ValidEnum, Enum> {
    private Set<String> allowedValues;

    @Override
    public void initialize(ValidEnum constraintAnnotation) {
        Class<? extends Enum> enumClass = constraintAnnotation.enumClass();
        allowedValues = Set.of(enumClass.getEnumConstants())
                .stream()
                .map(Enum::name)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isValid(Enum value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return allowedValues.contains(value.name());
    }
}
