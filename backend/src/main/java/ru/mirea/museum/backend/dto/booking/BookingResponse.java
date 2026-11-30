package ru.mirea.museum.backend.dto.booking;

import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        String code,
        Long visitorId,
        String visitorName,
        Long exhibitionId,
        String exhibitionTitle,
        LocalDate visitDate,
        BookingStatus status,
        Double price,
        boolean paid,
        BookingPriority priority,
        Set<String> tags,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long version,
        boolean archived
) {
}
