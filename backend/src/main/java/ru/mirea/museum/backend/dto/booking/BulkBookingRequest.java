package ru.mirea.museum.backend.dto.booking;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import ru.mirea.museum.backend.domain.BookingStatus;

import java.util.List;
import java.util.UUID;

public record BulkBookingRequest(
        @NotEmpty @Size(max = 100) List<UUID> ids,
        Action action,
        BookingStatus status,
        @Size(max = 40) String tag
) {
    public enum Action {
        ARCHIVE,
        RESTORE,
        CHANGE_STATUS,
        ADD_TAG,
        REMOVE_TAG
    }
}
