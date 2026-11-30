package ru.mirea.museum.backend.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.museum.backend.domain.BookingEntity;
import ru.mirea.museum.backend.domain.BookingNoteEntity;
import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;
import ru.mirea.museum.backend.domain.ExhibitionEntity;
import ru.mirea.museum.backend.domain.VisitorEntity;
import ru.mirea.museum.backend.dto.booking.BookingNoteRequest;
import ru.mirea.museum.backend.dto.booking.BookingNoteResponse;
import ru.mirea.museum.backend.dto.booking.BookingRequest;
import ru.mirea.museum.backend.dto.booking.BookingResponse;
import ru.mirea.museum.backend.dto.booking.BulkBookingRequest;
import ru.mirea.museum.backend.dto.booking.BulkBookingResponse;
import ru.mirea.museum.backend.dto.booking.ImportPreviewResponse;
import ru.mirea.museum.backend.error.BusinessException;
import ru.mirea.museum.backend.error.ConflictException;
import ru.mirea.museum.backend.error.EntityNotFoundException;
import ru.mirea.museum.backend.filter.BookingFilter;
import ru.mirea.museum.backend.filter.BookingSpecifications;
import ru.mirea.museum.backend.repository.BookingNoteRepository;
import ru.mirea.museum.backend.repository.BookingRepository;
import ru.mirea.museum.backend.repository.ExhibitionRepository;
import ru.mirea.museum.backend.repository.VisitorRepository;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class BookingService {

    private static final Set<BookingStatus> FINAL_STATUSES = Set.of(
            BookingStatus.COMPLETED, BookingStatus.CANCELLED);

    private final BookingRepository bookingRepository;
    private final VisitorRepository visitorRepository;
    private final ExhibitionRepository exhibitionRepository;
    private final BookingNoteRepository noteRepository;
    private final AuditService auditService;

    public BookingService(
            BookingRepository bookingRepository,
            VisitorRepository visitorRepository,
            ExhibitionRepository exhibitionRepository,
            BookingNoteRepository noteRepository,
            AuditService auditService
    ) {
        this.bookingRepository = bookingRepository;
        this.visitorRepository = visitorRepository;
        this.exhibitionRepository = exhibitionRepository;
        this.noteRepository = noteRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> findAll(BookingFilter filter, Pageable pageable) {
        return bookingRepository.findAll(BookingSpecifications.withFilter(filter), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BookingResponse findById(UUID id) {
        return toResponse(getByPublicId(id));
    }

    @Transactional
    public BookingResponse create(BookingRequest request) {
        BookingEntity booking = new BookingEntity();
        booking.setBookingCode(generateCode());
        fillAndValidate(booking, request, true);
        bookingRepository.save(booking);
        auditService.record("BOOKING_CREATED", "BOOKING", booking.getPublicId(),
                "Создано бронирование " + booking.getBookingCode());
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse update(UUID id, BookingRequest request) {
        BookingEntity booking = getByPublicId(id);
        if (request.version() == null || request.version() != booking.getVersion()) {
            throw new ConflictException("Бронирование уже изменено другим пользователем. Обновите данные.");
        }
        validateStatusTransition(booking.getStatus(), request.status());
        fillAndValidate(booking, request, false);
        bookingRepository.save(booking);
        auditService.record("BOOKING_UPDATED", "BOOKING", booking.getPublicId(),
                "Изменено бронирование " + booking.getBookingCode());
        return toResponse(booking);
    }

    @Transactional
    public void archive(UUID id) {
        BookingEntity booking = getByPublicId(id);
        booking.setArchived(true);
        bookingRepository.save(booking);
        auditService.record("BOOKING_ARCHIVED", "BOOKING", id,
                "Архивировано бронирование " + booking.getBookingCode());
    }

    @Transactional
    public BookingResponse restore(UUID id) {
        BookingEntity booking = getByPublicId(id);
        booking.setArchived(false);
        bookingRepository.save(booking);
        auditService.record("BOOKING_RESTORED", "BOOKING", id,
                "Восстановлено бронирование " + booking.getBookingCode());
        return toResponse(booking);
    }

    @Transactional
    public void deletePermanently(UUID id) {
        BookingEntity booking = getByPublicId(id);
        if (!booking.isArchived()) {
            throw new BusinessException("Окончательно удалить можно только архивное бронирование.");
        }
        bookingRepository.delete(booking);
        auditService.record("BOOKING_DELETED", "BOOKING", id,
                "Окончательно удалено бронирование " + booking.getBookingCode());
    }

    @Transactional
    public BulkBookingResponse bulk(BulkBookingRequest request) {
        List<UUID> successful = new ArrayList<>();
        List<BulkBookingResponse.BulkError> errors = new ArrayList<>();

        for (UUID id : request.ids()) {
            try {
                applyBulkOperation(getByPublicId(id), request);
                successful.add(id);
            } catch (RuntimeException exception) {
                errors.add(new BulkBookingResponse.BulkError(id, exception.getMessage()));
            }
        }
        return new BulkBookingResponse(successful, errors);
    }

    @Transactional(readOnly = true)
    public List<BookingNoteResponse> getNotes(UUID bookingId) {
        BookingEntity booking = getByPublicId(bookingId);
        return noteRepository.findByBookingIdOrderByPinnedDescCreatedAtDesc(booking.getId())
                .stream().map(this::toNoteResponse).toList();
    }

    @Transactional
    public BookingNoteResponse addNote(UUID bookingId, BookingNoteRequest request, String author) {
        BookingNoteEntity note = new BookingNoteEntity();
        note.setBooking(getByPublicId(bookingId));
        note.setText(request.text().trim());
        note.setPinned(request.pinned());
        note.setAuthor(author);
        note.setCreatedAt(LocalDateTime.now());
        note.setUpdatedAt(note.getCreatedAt());
        noteRepository.save(note);
        auditService.record("NOTE_CREATED", "BOOKING", bookingId, "Добавлена заметка к бронированию");
        return toNoteResponse(note);
    }

    @Transactional
    public BookingNoteResponse updateNote(UUID bookingId, Long noteId, BookingNoteRequest request, String author) {
        BookingEntity booking = getByPublicId(bookingId);
        BookingNoteEntity note = getNote(noteId, booking);
        note.setText(request.text().trim());
        note.setPinned(request.pinned());
        note.setAuthor(author);
        note.setUpdatedAt(LocalDateTime.now());
        noteRepository.save(note);
        auditService.record("NOTE_UPDATED", "BOOKING", bookingId, "Изменена заметка бронирования");
        return toNoteResponse(note);
    }

    @Transactional
    public void deleteNote(UUID bookingId, Long noteId) {
        BookingEntity booking = getByPublicId(bookingId);
        noteRepository.delete(getNote(noteId, booking));
        auditService.record("NOTE_DELETED", "BOOKING", bookingId, "Удалена заметка бронирования");
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(BookingFilter filter) {
        List<BookingEntity> bookings = bookingRepository.findAll(BookingSpecifications.withFilter(filter));
        try (StringWriter writer = new StringWriter();
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader("code", "visitorId", "exhibitionId", "visitDate", "status", "price", "paid", "tags")
                     .get())) {
            for (BookingEntity booking : bookings) {
                printer.printRecord(
                        booking.getBookingCode(), booking.getVisitor().getId(), booking.getExhibition().getId(),
                        booking.getVisitDate(), booking.getStatus(), booking.getPrice(), booking.isPaid(),
                        String.join(";", booking.getTags()));
            }
            printer.flush();
            return writer.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сформировать CSV.", exception);
        }
    }

    public ImportPreviewResponse previewImport(MultipartFile file) {
        List<String> errors = new ArrayList<>();
        int valid = 0;
        try (CSVParser parser = readCsv(file)) {
            for (CSVRecord record : parser) {
                try {
                    parseImportRecord(record);
                    valid++;
                } catch (RuntimeException exception) {
                    errors.add("Строка " + record.getRecordNumber() + ": " + exception.getMessage());
                }
            }
        } catch (IOException exception) {
            throw new BusinessException("Не удалось прочитать CSV-файл.");
        }
        return new ImportPreviewResponse(valid, errors.size(), errors.stream().limit(50).toList());
    }

    @Transactional
    public ImportPreviewResponse applyImport(MultipartFile file, boolean updateExisting) {
        List<String> errors = new ArrayList<>();
        int saved = 0;
        try (CSVParser parser = readCsv(file)) {
            for (CSVRecord record : parser) {
                try {
                    ImportRow row = parseImportRecord(record);
                    BookingEntity booking = bookingRepository.findByBookingCodeIgnoreCase(row.code())
                            .orElseGet(BookingEntity::new);
                    if (booking.getId() != null && !updateExisting) {
                        throw new BusinessException("Код уже существует.");
                    }
                    booking.setBookingCode(row.code());
                    fillAndValidate(booking, row.request(), booking.getId() == null);
                    bookingRepository.save(booking);
                    saved++;
                } catch (RuntimeException exception) {
                    errors.add("Строка " + record.getRecordNumber() + ": " + exception.getMessage());
                }
            }
        } catch (IOException exception) {
            throw new BusinessException("Не удалось прочитать CSV-файл.");
        }
        auditService.record("BOOKING_IMPORT", "BOOKING", null, "Импортировано строк: " + saved);
        return new ImportPreviewResponse(saved, errors.size(), errors.stream().limit(50).toList());
    }

    private void fillAndValidate(BookingEntity booking, BookingRequest request, boolean creating) {
        VisitorEntity visitor = visitorRepository.findById(request.visitorId())
                .orElseThrow(() -> new BusinessException("Посетитель не найден."));
        ExhibitionEntity exhibition = exhibitionRepository.findById(request.exhibitionId())
                .orElseThrow(() -> new BusinessException("Выставка не найдена."));

        if (!exhibition.isActive()) {
            throw new BusinessException("Нельзя оформить бронирование на отключённую выставку.");
        }
        if (creating && request.visitDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Нельзя создать бронирование на прошедшую дату.");
        }
        if (request.visitDate().isBefore(exhibition.getStartDate())
                || request.visitDate().isAfter(exhibition.getEndDate())) {
            throw new BusinessException("Дата посещения должна входить в период работы выставки.");
        }
        if ((request.status() == BookingStatus.CONFIRMED || request.status() == BookingStatus.COMPLETED)
                && request.price() == null) {
            throw new BusinessException("Для подтверждённого или завершённого бронирования нужна цена.");
        }
        if (request.paid() && request.price() == null) {
            throw new BusinessException("Оплаченное бронирование должно иметь цену.");
        }
        if (request.status() == BookingStatus.COMPLETED && !request.paid()) {
            throw new BusinessException("Завершённое бронирование должно быть оплачено.");
        }
        if (creating && FINAL_STATUSES.contains(request.status())) {
            throw new BusinessException("Новое бронирование нельзя сразу создать в конечном статусе.");
        }

        booking.setVisitor(visitor);
        booking.setExhibition(exhibition);
        booking.setVisitDate(request.visitDate());
        booking.setStatus(request.status());
        booking.setPrice(request.price());
        booking.setPaid(request.paid());
        booking.setTags(normalizeTags(request.tags()));
        booking.setPriority(calculatePriority(request.visitDate(), request.status()));
    }

    private void validateStatusTransition(BookingStatus oldStatus, BookingStatus newStatus) {
        if (oldStatus == newStatus) {
            return;
        }
        if (FINAL_STATUSES.contains(oldStatus)) {
            throw new BusinessException("Бронирование в конечном статусе изменять нельзя.");
        }
        boolean allowed = oldStatus == BookingStatus.CREATED
                && (newStatus == BookingStatus.CONFIRMED || newStatus == BookingStatus.CANCELLED)
                || oldStatus == BookingStatus.CONFIRMED
                && (newStatus == BookingStatus.COMPLETED || newStatus == BookingStatus.CANCELLED);
        if (!allowed) {
            throw new BusinessException("Недопустимый переход статуса: " + oldStatus + " → " + newStatus + ".");
        }
    }

    private void applyBulkOperation(BookingEntity booking, BulkBookingRequest request) {
        if (request.action() == null) {
            throw new BusinessException("Не выбрана массовая операция.");
        }
        switch (request.action()) {
            case ARCHIVE -> booking.setArchived(true);
            case RESTORE -> booking.setArchived(false);
            case CHANGE_STATUS -> {
                if (request.status() == null) {
                    throw new BusinessException("Не выбран статус.");
                }
                validateStatusTransition(booking.getStatus(), request.status());
                if ((request.status() == BookingStatus.CONFIRMED || request.status() == BookingStatus.COMPLETED)
                        && booking.getPrice() == null) {
                    throw new BusinessException("Для этого статуса у бронирования должна быть цена.");
                }
                if (request.status() == BookingStatus.COMPLETED && !booking.isPaid()) {
                    throw new BusinessException("Завершить можно только оплаченное бронирование.");
                }
                booking.setStatus(request.status());
                booking.setPriority(calculatePriority(booking.getVisitDate(), request.status()));
            }
            case ADD_TAG -> booking.getTags().add(requireTag(request.tag()));
            case REMOVE_TAG -> booking.getTags().remove(requireTag(request.tag()));
        }
        bookingRepository.save(booking);
    }

    private String requireTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new BusinessException("Тег не указан.");
        }
        return tag.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        if (tags != null) {
            tags.stream().filter(tag -> tag != null && !tag.isBlank())
                    .map(tag -> tag.trim().toLowerCase(Locale.ROOT))
                    .forEach(normalized::add);
        }
        return normalized;
    }

    public BookingPriority calculatePriority(LocalDate visitDate, BookingStatus status) {
        if (FINAL_STATUSES.contains(status)) {
            return BookingPriority.NORMAL;
        }
        if (visitDate.isBefore(LocalDate.now())) {
            return BookingPriority.OVERDUE;
        }
        if (!visitDate.isAfter(LocalDate.now().plusDays(7))) {
            return BookingPriority.UPCOMING;
        }
        return BookingPriority.NORMAL;
    }

    private BookingEntity getByPublicId(UUID id) {
        return bookingRepository.findByPublicId(id)
                .orElseThrow(() -> new EntityNotFoundException("Бронирование не найдено."));
    }

    private BookingNoteEntity getNote(Long noteId, BookingEntity booking) {
        BookingNoteEntity note = noteRepository.findById(noteId)
                .orElseThrow(() -> new EntityNotFoundException("Заметка не найдена."));
        if (!note.getBooking().getId().equals(booking.getId())) {
            throw new EntityNotFoundException("Заметка не относится к этому бронированию.");
        }
        return note;
    }

    private String generateCode() {
        String code;
        do {
            code = "BKG-" + LocalDate.now().toString().replace("-", "") + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        } while (bookingRepository.findByBookingCodeIgnoreCase(code).isPresent());
        return code;
    }

    private BookingResponse toResponse(BookingEntity booking) {
        return new BookingResponse(
                booking.getPublicId(), booking.getBookingCode(), booking.getVisitor().getId(),
                booking.getVisitor().getFullName(), booking.getExhibition().getId(),
                booking.getExhibition().getTitle(), booking.getVisitDate(), booking.getStatus(),
                booking.getPrice(), booking.isPaid(), booking.getPriority(), booking.getTags(),
                booking.getCreatedAt(), booking.getUpdatedAt(), booking.getVersion(), booking.isArchived());
    }

    private BookingNoteResponse toNoteResponse(BookingNoteEntity note) {
        return new BookingNoteResponse(
                note.getId(), note.getText(), note.getAuthor(), note.isPinned(),
                note.getCreatedAt(), note.getUpdatedAt());
    }

    private CSVParser readCsv(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("CSV-файл не выбран.");
        }
        return CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get()
                .parse(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
    }

    private ImportRow parseImportRecord(CSVRecord record) {
        try {
            String code = record.get("code").trim();
            if (code.isBlank()) {
                throw new BusinessException("Код бронирования пустой.");
            }
            Set<String> tags = new LinkedHashSet<>();
            String tagValue = record.isMapped("tags") ? record.get("tags") : "";
            if (!tagValue.isBlank()) {
                for (String tag : tagValue.split(";")) {
                    tags.add(tag);
                }
            }
            Double price = record.get("price").isBlank() ? null : Double.valueOf(record.get("price"));
            BookingRequest request = new BookingRequest(
                    Long.valueOf(record.get("visitorId")),
                    Long.valueOf(record.get("exhibitionId")),
                    LocalDate.parse(record.get("visitDate")),
                    BookingStatus.valueOf(record.get("status").toUpperCase(Locale.ROOT)),
                    price,
                    Boolean.parseBoolean(record.get("paid")),
                    tags,
                    null);
            return new ImportRow(code, request);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("Некорректный формат данных.");
        }
    }

    private record ImportRow(String code, BookingRequest request) {
    }
}
