package ru.mirea.museum.backend.service;

import org.junit.jupiter.api.Test;
import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;
import ru.mirea.museum.backend.repository.BookingNoteRepository;
import ru.mirea.museum.backend.repository.BookingRepository;
import ru.mirea.museum.backend.repository.ExhibitionRepository;
import ru.mirea.museum.backend.repository.VisitorRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BookingServiceTest {

    private final BookingService service = new BookingService(
            mock(BookingRepository.class),
            mock(VisitorRepository.class),
            mock(ExhibitionRepository.class),
            mock(BookingNoteRepository.class),
            mock(AuditService.class));

    @Test
    void calculatesUpcomingPriorityForNearestWeek() {
        BookingPriority priority = service.calculatePriority(
                LocalDate.now().plusDays(4), BookingStatus.CONFIRMED);

        assertThat(priority).isEqualTo(BookingPriority.UPCOMING);
    }

    @Test
    void finalStatusAlwaysHasNormalPriority() {
        BookingPriority priority = service.calculatePriority(
                LocalDate.now().minusDays(10), BookingStatus.COMPLETED);

        assertThat(priority).isEqualTo(BookingPriority.NORMAL);
    }
}
