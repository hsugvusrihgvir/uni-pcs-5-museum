package ru.mirea.museum.backend.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.museum.backend.domain.AuditEventEntity;
import ru.mirea.museum.backend.dto.admin.AuditResponse;
import ru.mirea.museum.backend.dto.admin.CreateUserRequest;
import ru.mirea.museum.backend.dto.admin.ResetPasswordRequest;
import ru.mirea.museum.backend.dto.admin.UserRequest;
import ru.mirea.museum.backend.dto.admin.UserResponse;
import ru.mirea.museum.backend.repository.AuditEventRepository;
import ru.mirea.museum.backend.service.AdminUserService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService userService;
    private final AuditEventRepository auditRepository;

    public AdminController(AdminUserService userService, AuditEventRepository auditRepository) {
        this.userService = userService;
        this.auditRepository = auditRepository;
    }

    @GetMapping("/users")
    public Page<UserResponse> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return userService.findAll(PageRequest.of(
                Math.max(page, 0), Math.max(1, Math.min(size, 100)), Sort.by("email")));
    }

    @PostMapping("/users")
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return userService.update(id, request);
    }

    @PostMapping("/users/{id}/reset-password")
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.temporaryPassword());
    }

    @GetMapping("/audit")
    public Page<AuditResponse> audit(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Specification<AuditEventEntity> specification = (root, query, builder) -> {
            if (search == null || search.isBlank()) {
                return builder.conjunction();
            }
            String pattern = "%" + search.trim().toLowerCase() + "%";
            return builder.or(
                    builder.like(builder.lower(root.get("username")), pattern),
                    builder.like(builder.lower(root.get("eventType")), pattern),
                    builder.like(builder.lower(root.get("description")), pattern));
        };
        return auditRepository.findAll(
                        specification,
                        PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 100)),
                                Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::toAuditResponse);
    }

    private AuditResponse toAuditResponse(AuditEventEntity event) {
        return new AuditResponse(
                event.getId(), event.getUsername(), event.getEventType(), event.getEntityType(),
                event.getEntityId(), event.getDescription(), event.getCorrelationId(), event.getCreatedAt());
    }
}
