package ru.mirea.museum.backend.dto.analytics;

import java.util.Map;

public record AnalyticsResponse(
        long total,
        long active,
        long archived,
        long paid,
        double averagePrice,
        Map<String, Long> byStatus,
        Map<String, Long> byExhibition,
        Map<String, Long> byPriority
) {
}
