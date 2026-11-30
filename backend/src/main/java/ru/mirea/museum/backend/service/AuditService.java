package ru.mirea.museum.backend.service;

import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import ru.mirea.museum.backend.domain.AuditEventEntity;
import ru.mirea.museum.backend.repository.AuditEventRepository;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditEventRepository auditRepository;

    public AuditService(AuditEventRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void record(String eventType, String entityType, UUID entityId, String description) {
        recordAs(currentUsername(), eventType, entityType, entityId, description);
    }

    public void recordAs(String username, String eventType, String entityType, UUID entityId, String description) {
        AuditEventEntity event = new AuditEventEntity();
        event.setUsername(username);
        event.setEventType(eventType);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setDescription(description);
        event.setCorrelationId(MDC.get("correlationId"));
        event.setCreatedAt(LocalDateTime.now());
        auditRepository.save(event);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "system";
        }
        return authentication.getName();
    }
}
