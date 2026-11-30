package ru.mirea.museum.backend.error;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiError(
        LocalDateTime timestamp,
        int status,
        String message,
        String correlationId,
        Map<String, String> fieldErrors
) {
}
