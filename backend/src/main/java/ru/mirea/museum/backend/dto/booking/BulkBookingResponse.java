package ru.mirea.museum.backend.dto.booking;

import java.util.List;
import java.util.UUID;

public record BulkBookingResponse(
        List<UUID> successfulIds,
        List<BulkError> errors
) {
    public record BulkError(UUID id, String message) {
    }
}
