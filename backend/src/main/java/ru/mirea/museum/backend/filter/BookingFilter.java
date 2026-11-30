package ru.mirea.museum.backend.filter;

import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;

public record BookingFilter(
        String search,
        Long exhibitionId,
        BookingStatus status,
        Boolean paid,
        BookingPriority priority,
        String tag,
        Boolean archived,
        Double price,
        PriceOperation priceOperation
) {
    public enum PriceOperation {
        LESS_THAN,
        EQUAL,
        GREATER_THAN
    }
}
