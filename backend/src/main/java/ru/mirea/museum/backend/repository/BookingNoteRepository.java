package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.museum.backend.domain.BookingNoteEntity;

import java.util.List;

public interface BookingNoteRepository extends JpaRepository<BookingNoteEntity, Long> {

    List<BookingNoteEntity> findByBookingIdOrderByPinnedDescCreatedAtDesc(Long bookingId);
}
