package ua.op.pcstore.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ApiErrorDto(
        String code,
        String message,
        int status,
        Instant timestamp,
        List<FieldErrorItem> fieldErrors,
        Map<String, Object> details
) {
    public record FieldErrorItem(String field, String message) {}

    public static ApiErrorDto of(String code, String message, int status) {
        return new ApiErrorDto(code, message, status, Instant.now(), List.of(), Map.of());
    }

    public static ApiErrorDto withFields(String code, String message, int status, List<FieldErrorItem> fieldErrors) {
        return new ApiErrorDto(code, message, status, Instant.now(), fieldErrors, Map.of());
    }

    public static ApiErrorDto withDetails(String code, String message, int status, Map<String, Object> details) {
        return new ApiErrorDto(code, message, status, Instant.now(), List.of(), details);
    }
}
