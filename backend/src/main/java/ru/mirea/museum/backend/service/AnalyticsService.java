package ru.mirea.museum.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.museum.backend.domain.BookingEntity;
import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;
import ru.mirea.museum.backend.dto.analytics.AnalyticsResponse;
import ru.mirea.museum.backend.repository.BookingRepository;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final BookingRepository bookingRepository;

    public AnalyticsService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse getSummary() {
        List<BookingEntity> bookings = bookingRepository.findAll();
        List<BookingEntity> active = bookings.stream().filter(booking -> !booking.isArchived()).toList();
        double averagePrice = active.stream()
                .filter(booking -> booking.getPrice() != null)
                .mapToDouble(BookingEntity::getPrice)
                .average()
                .orElse(0.0);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        Arrays.stream(BookingStatus.values()).forEach(status -> byStatus.put(
                status.name(), active.stream().filter(booking -> booking.getStatus() == status).count()));

        Map<String, Long> byPriority = new LinkedHashMap<>();
        Arrays.stream(BookingPriority.values()).forEach(priority -> byPriority.put(
                priority.name(), active.stream().filter(booking -> booking.getPriority() == priority).count()));

        Map<String, Long> byExhibition = active.stream().collect(Collectors.groupingBy(
                booking -> booking.getExhibition().getTitle(), LinkedHashMap::new, Collectors.counting()));

        return new AnalyticsResponse(
                bookings.size(), active.size(), bookings.size() - active.size(),
                active.stream().filter(BookingEntity::isPaid).count(), averagePrice,
                byStatus, byExhibition, byPriority);
    }
}
