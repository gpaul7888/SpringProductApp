package com.company.project.auth.auth.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * FILE ROLE: Custom Bean Validation constraint bounding a String's UTF-8 byte length.
 * WHY IT EXISTS: BCrypt truncates/rejects inputs beyond 72 bytes, not 72 characters;
 * multi-byte UTF-8 passwords can exceed 72 bytes while passing @Size(max = 72).
 *
 * CRUD DATA FLOW:
 * - PREVIOUS FILE: auth/dto/SignupRequest.java (annotates `password` field)
 * - NEXT FILE:     auth/dto/MaxUtf8BytesValidator.java -> GlobalExceptionHandler (HTTP 400 `errors.password`)
 */
@Documented
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxUtf8Bytes {

    // Maximum permitted byte length when encoded as UTF-8.
    int value();

    // Default error message surfaced in RFC 9457 ProblemDetail `errors.password`.
    String message() default "Must be at most {value} bytes in UTF-8";

    // Standard Bean Validation metadata hooks.
    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
