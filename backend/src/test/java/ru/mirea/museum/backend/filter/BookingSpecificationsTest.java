package ru.mirea.museum.backend.filter;

import org.junit.jupiter.api.Test;
import ru.mirea.museum.backend.domain.BookingStatus;

import static org.assertj.core.api.Assertions.assertThat;

class BookingSpecificationsTest {

    @Test
    void createsSpecificationForSearchAndStatus() {
        BookingFilter filter = new BookingFilter(
                "авангард", null, BookingStatus.CONFIRMED,
                true, null, null, false, null, null);

        assertThat(BookingSpecifications.withFilter(filter)).isNotNull();
    }
}
