package com.cicc.platform.shared.application.result;

import org.jspecify.annotations.NullMarked;

/**
 * Represents an error that occurred in the application layer.
 * Designed to be easily mapped to HTTP responses and provide structured error information.
 *
 * @param code     A machine-readable error code (e.g., "PROFILE_NOT_FOUND", "USER_CONFLICT")
 * @param message  A human-readable error message
 * @param details  Optional additional context about the error
 */
@NullMarked
public record ApplicationError(
        String code,
        String message,
        String details) {

    /**
     * Creates an ApplicationError with code and message only.
     */
    public ApplicationError(String code, String message) {
        this(code, message, null);
    }

    /**
     * Validation error: input data is invalid or violates constraints
     */
    public static ApplicationError validationError(String fieldOrConcept, String reason) {
        return new ApplicationError(
                "VALIDATION_ERROR",
                "Validation failed: %s".formatted(fieldOrConcept),
                reason);
    }

    /**
     * Not found error: the requested resource does not exist
     */
    public static ApplicationError notFound(String resourceType, String identifier) {
        return new ApplicationError(
                "%s_NOT_FOUND".formatted(resourceType.toUpperCase()),
                "%s not found: %s".formatted(resourceType, identifier),
                null);
    }

    /**
     * Business rule violation error: operation violates domain constraints
     */
    public static ApplicationError businessRuleViolation(String rule, String reason) {
        return new ApplicationError(
                "BUSINESS_RULE_VIOLATION",
                "Business rule violation: %s".formatted(rule),
                reason);
    }

    /**
     * Conflict error: operation cannot be completed due to conflicting state
     */
    public static ApplicationError conflict(String resource, String reason) {
        return new ApplicationError(
                "%s_CONFLICT".formatted(resource.toUpperCase()),
                "Conflict with %s".formatted(resource),
                reason);
    }

    /**
     * The caller could not be authenticated (wrong or missing credentials).
     *
     * @param reason why authentication failed; never says whether the user exists
     * @return an UNAUTHORIZED error
     */
    public static ApplicationError unauthorized(String reason) {
        return new ApplicationError(
                "UNAUTHORIZED",
                "Authentication failed",
                reason);
    }

    /**
     * The caller is authenticated but lacks the permission the operation needs.
     *
     * @param reason the missing permission or rule
     * @return a FORBIDDEN error
     */
    public static ApplicationError forbidden(String reason) {
        return new ApplicationError(
                "FORBIDDEN",
                "Access denied",
                reason);
    }

    /**
     * The caller made too many failed attempts and must wait before trying again.
     *
     * @param minutes whole minutes left until the caller can try again
     * @return a TOO_MANY_REQUESTS error whose details are the minutes left
     */
    public static ApplicationError tooManyRequests(long minutes) {
        return new ApplicationError(
                "TOO_MANY_REQUESTS",
                "Too many failed attempts",
                Long.toString(minutes));
    }

    /**
     * Unexpected error: something went wrong that shouldn't have
     */
    public static ApplicationError unexpected(String context, String reason) {
        return new ApplicationError(
                "UNEXPECTED_ERROR",
                "Unexpected error in %s".formatted(context),
                reason);
    }
}
