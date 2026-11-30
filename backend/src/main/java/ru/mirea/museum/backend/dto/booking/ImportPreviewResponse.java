package ru.mirea.museum.backend.dto.booking;

import java.util.List;

public record ImportPreviewResponse(
        int validRows,
        int invalidRows,
        List<String> errors
) {
}
