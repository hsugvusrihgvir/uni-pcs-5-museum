package ru.mirea.museum.backend.dto.reference;

import java.time.LocalDate;

public record ExhibitionResponse(
        Long id,
        String title,
        String description,
        String photoUrl,
        LocalDate startDate,
        LocalDate endDate,
        Integer hallNumber,
        boolean active,
        long version
) {
}
