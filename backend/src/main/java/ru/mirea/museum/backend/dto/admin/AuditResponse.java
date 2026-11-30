package ru.mirea.museum.backend.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditResponse(
        Long id,
        String username,
        String eventType,
        String entityType,
        UUID entityId,
        String description,
        String correlationId,
        LocalDateTime createdAt
) {
}
