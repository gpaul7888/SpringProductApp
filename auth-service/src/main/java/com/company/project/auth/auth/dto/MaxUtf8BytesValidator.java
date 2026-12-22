package com.company.project.auth.auth.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

/**
 * FILE ROLE: Validator implementation for @MaxUtf8Bytes.
 * WHY IT EXISTS: Measures real UTF-8 byte length so BCrypt's 72-byte limit is enforced
 * accurately for ASCII, accented characters, and emoji passwords alike.
 *
 * CRUD DATA FLOW:
 * - PREVIOUS FILE: auth/dto/MaxUtf8Bytes.java (triggered by @Valid on SignupRequest)
 * - NEXT FILE:     AuthController.signup() (on pass) or GlobalExceptionHandler (HTTP 400 on fail)
 */
public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {

    private int maxBytes;

    // Captures the limit configured on @MaxUtf8Bytes(72).
    @Override
    public void initialize(MaxUtf8Bytes constraintAnnotation) {
        this.maxBytes = constraintAnnotation.value();
    }

    // Null values pass so @NotBlank remains responsible for required checks.
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.getBytes(StandardCharsets.UTF_8).length <= maxBytes;
    }
}
