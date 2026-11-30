package ru.mirea.museum.backend.dto.booking;

import java.time.LocalDateTime;

public record BookingNoteResponse(
        Long id,
        String text,
        String author,
        boolean pinned,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
