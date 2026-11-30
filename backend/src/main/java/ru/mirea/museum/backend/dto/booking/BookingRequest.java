package ru.mirea.museum.backend.dto.booking;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mirea.museum.backend.domain.BookingStatus;

import java.time.LocalDate;
import java.util.Set;

public record BookingRequest(
        @NotNull @Positive Long visitorId,
        @NotNull @Positive Long exhibitionId,
        @NotNull LocalDate visitDate,
        @NotNull BookingStatus status,
        @Positive Double price,
        boolean paid,
        @Size(max = 10) Set<@Size(min = 1, max = 40) String> tags,
        Long version
) {
}
