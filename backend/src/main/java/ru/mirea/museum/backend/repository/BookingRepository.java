package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.mirea.museum.backend.domain.BookingEntity;
import ru.mirea.museum.backend.domain.BookingStatus;

import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<BookingEntity, Long>, JpaSpecificationExecutor<BookingEntity> {

    Optional<BookingEntity> findByPublicId(UUID publicId);

    Optional<BookingEntity> findByBookingCodeIgnoreCase(String bookingCode);

    long countByArchived(boolean archived);

    long countByStatusAndArchivedFalse(BookingStatus status);

    long countByPaidTrueAndArchivedFalse();
}
