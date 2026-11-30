package ru.mirea.museum.backend.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.museum.backend.domain.BookingPriority;
import ru.mirea.museum.backend.domain.BookingStatus;
import ru.mirea.museum.backend.dto.booking.BookingNoteRequest;
import ru.mirea.museum.backend.dto.booking.BookingNoteResponse;
import ru.mirea.museum.backend.dto.booking.BookingRequest;
import ru.mirea.museum.backend.dto.booking.BookingResponse;
import ru.mirea.museum.backend.dto.booking.BulkBookingRequest;
import ru.mirea.museum.backend.dto.booking.BulkBookingResponse;
import ru.mirea.museum.backend.dto.booking.ImportPreviewResponse;
import ru.mirea.museum.backend.error.BusinessException;
import ru.mirea.museum.backend.filter.BookingFilter;
import ru.mirea.museum.backend.service.BookingService;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private static final Set<String> SORT_FIELDS = Set.of(
            "visitDate", "price", "createdAt", "updatedAt", "bookingCode", "status");

    private final BookingService bookingService;
    private final boolean permanentDeleteEnabled;

    public BookingController(
            BookingService bookingService,
            @Value("${app.permanent-delete-enabled:false}") boolean permanentDeleteEnabled
    ) {
        this.bookingService = bookingService;
        this.permanentDeleteEnabled = permanentDeleteEnabled;
    }

    @GetMapping
    public Page<BookingResponse> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long exhibitionId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Boolean paid,
            @RequestParam(required = false) BookingPriority priority,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") Boolean archived,
            @RequestParam(required = false) Double price,
            @RequestParam(required = false) BookingFilter.PriceOperation priceOperation,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "visitDate") String sort,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        if (!SORT_FIELDS.contains(sort)) {
            throw new BusinessException("Недопустимое поле сортировки.");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(1, Math.min(size, 100));
        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        BookingFilter filter = new BookingFilter(
                search, exhibitionId, status, paid, priority, tag, archived, price, priceOperation);
        return bookingService.findAll(filter, PageRequest.of(safePage, safeSize, Sort.by(sortDirection, sort)));
    }

    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable UUID id) {
        return bookingService.findById(id);
    }

    @PostMapping
    public BookingResponse create(@Valid @RequestBody BookingRequest request) {
        return bookingService.create(request);
    }

    @PutMapping("/{id}")
    public BookingResponse update(@PathVariable UUID id, @Valid @RequestBody BookingRequest request) {
        return bookingService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(@PathVariable UUID id) {
        bookingService.archive(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    public BookingResponse restore(@PathVariable UUID id) {
        return bookingService.restore(id);
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deletePermanently(@PathVariable UUID id) {
        if (!permanentDeleteEnabled) {
            throw new BusinessException("Окончательное удаление отключено в настройках.");
        }
        bookingService.deletePermanently(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/bulk")
    public BulkBookingResponse bulk(@Valid @RequestBody BulkBookingRequest request) {
        return bookingService.bulk(request);
    }

    @GetMapping("/{id}/notes")
    public List<BookingNoteResponse> getNotes(@PathVariable UUID id) {
        return bookingService.getNotes(id);
    }

    @PostMapping("/{id}/notes")
    public BookingNoteResponse addNote(
            @PathVariable UUID id,
            @Valid @RequestBody BookingNoteRequest request,
            Authentication authentication
    ) {
        return bookingService.addNote(id, request, authentication.getName());
    }

    @PutMapping("/{id}/notes/{noteId}")
    public BookingNoteResponse updateNote(
            @PathVariable UUID id,
            @PathVariable Long noteId,
            @Valid @RequestBody BookingNoteRequest request,
            Authentication authentication
    ) {
        return bookingService.updateNote(id, noteId, request, authentication.getName());
    }

    @DeleteMapping("/{id}/notes/{noteId}")
    public ResponseEntity<Void> deleteNote(@PathVariable UUID id, @PathVariable Long noteId) {
        bookingService.deleteNote(id, noteId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportPreviewResponse previewImport(@RequestPart("file") MultipartFile file) {
        return bookingService.previewImport(file);
    }

    @PostMapping(value = "/import/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportPreviewResponse applyImport(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean updateExisting
    ) {
        return bookingService.applyImport(file, updateExisting);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long exhibitionId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Boolean paid,
            @RequestParam(required = false) BookingPriority priority,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") Boolean archived
    ) {
        BookingFilter filter = new BookingFilter(
                search, exhibitionId, status, paid, priority, tag, archived, null, null);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=museum-bookings.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bookingService.exportCsv(filter));
    }
}
