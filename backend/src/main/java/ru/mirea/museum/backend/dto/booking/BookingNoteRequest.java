package ru.mirea.museum.backend.dto.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingNoteRequest(
        @NotBlank @Size(max = 2000) String text,
        boolean pinned
) {
}
