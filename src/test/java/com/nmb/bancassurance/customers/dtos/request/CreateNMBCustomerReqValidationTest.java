package com.nmb.bancassurance.customers.dtos.request;

import com.nmb.bancassurance.customers.enumeration.IdType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateNMBCustomerReqValidationTest {

    private static final String IDENTITY_PAIR_MESSAGE =
            "idType and idNumber must both be null or both be provided; idNumber must not be blank and must match idType";

    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void allowsIdentityTypeAndNumberToBothBeAbsent() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(null);
        request.setIdNumber(null);

        assertFalse(hasIdentityViolation(request));
    }

    @Test
    void rejectsIdentityWhenOnlyTypeIsProvided() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.OTHER);
        request.setIdNumber(null);

        assertTrue(hasIdentityViolation(request));
    }

    @Test
    void rejectsIdentityWhenOnlyNumberIsProvided() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(null);
        request.setIdNumber("WARDID:123456");

        assertTrue(hasIdentityViolation(request));
    }

    @Test
    void rejectsIdentityWhenNumberIsBlank() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.OTHER);
        request.setIdNumber(" ");

        assertTrue(hasIdentityViolation(request));
    }

    @Test
    void allowsLenientIdentityTypeWhenNumberIsPresent() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.TIN);
        request.setIdNumber("TIN123");

        assertFalse(hasIdentityViolation(request));
    }

    @Test
    void rejectsStrictIdentityTypeWhenNumberIsMalformed() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.NATIONAL_ID);
        request.setIdNumber("ABC123");

        assertTrue(hasIdentityViolation(request));
    }

    @Test
    void normalizesStrictIdentityNumberAfterValidation() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.NATIONAL_ID);
        request.setIdNumber(" 12345678901234567890 ");

        assertFalse(hasIdentityViolation(request));
        assertEquals("12345678901234567890", request.toIdentification().getIdNumber());
    }

    @Test
    void allowsOtherIdentityNumberUpToOneHundredCharacters() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.OTHER);
        request.setIdNumber("A".repeat(100));

        assertFalse(hasIdentityViolation(request));
    }

    @Test
    void rejectsIdentityNumberOverOneHundredCharacters() {
        CreateNMBCustomerReq request = validRequest();
        request.setIdType(IdType.OTHER);
        request.setIdNumber("A".repeat(101));

        Set<ConstraintViolation<CreateNMBCustomerReq>> violations = validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(violation -> violation.getMessage()
                        .equals("Identity number can not be more than 100 characters")));
    }

    private boolean hasIdentityViolation(CreateNMBCustomerReq request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .anyMatch(message -> message.equals(IDENTITY_PAIR_MESSAGE)
                        || message.equals("Identity number can not be more than 100 characters"));
    }

    private CreateNMBCustomerReq validRequest() {
        return CreateNMBCustomerReq.builder()
                .firstName("Jane")
                .lastName("Doe")
                .idType(IdType.OTHER)
                .idNumber("WARDID:123456")
                .build();
    }
}
