package ru.mirea.museum.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.museum.backend.domain.ExhibitionEntity;
import ru.mirea.museum.backend.dto.reference.ExhibitionRequest;
import ru.mirea.museum.backend.dto.reference.ExhibitionResponse;
import ru.mirea.museum.backend.dto.reference.VisitorResponse;
import ru.mirea.museum.backend.error.BusinessException;
import ru.mirea.museum.backend.error.EntityNotFoundException;
import ru.mirea.museum.backend.repository.ExhibitionRepository;
import ru.mirea.museum.backend.repository.VisitorRepository;

import java.util.List;

@Service
public class ReferenceService {

    private final ExhibitionRepository exhibitionRepository;
    private final VisitorRepository visitorRepository;
    private final AuditService auditService;

    public ReferenceService(
            ExhibitionRepository exhibitionRepository,
            VisitorRepository visitorRepository,
            AuditService auditService
    ) {
        this.exhibitionRepository = exhibitionRepository;
        this.visitorRepository = visitorRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ExhibitionResponse> getExhibitions() {
        return exhibitionRepository.findAllByOrderByTitleAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<VisitorResponse> getVisitors() {
        return visitorRepository.findAll().stream()
                .map(visitor -> new VisitorResponse(visitor.getId(), visitor.getFullName(), visitor.getEmail()))
                .toList();
    }

    @Transactional
    public ExhibitionResponse createExhibition(ExhibitionRequest request) {
        validateDates(request);
        ExhibitionEntity exhibition = new ExhibitionEntity();
        fill(exhibition, request);
        exhibitionRepository.save(exhibition);
        auditService.record("EXHIBITION_CREATED", "EXHIBITION", null, "Создана выставка " + exhibition.getTitle());
        return toResponse(exhibition);
    }

    @Transactional
    public ExhibitionResponse updateExhibition(Long id, ExhibitionRequest request) {
        validateDates(request);
        ExhibitionEntity exhibition = getExhibition(id);
        fill(exhibition, request);
        exhibitionRepository.save(exhibition);
        auditService.record("EXHIBITION_UPDATED", "EXHIBITION", null, "Изменена выставка " + exhibition.getTitle());
        return toResponse(exhibition);
    }

    @Transactional
    public ExhibitionResponse setExhibitionActive(Long id, boolean active) {
        ExhibitionEntity exhibition = getExhibition(id);
        exhibition.setActive(active);
        exhibitionRepository.save(exhibition);
        auditService.record("EXHIBITION_STATE_CHANGED", "EXHIBITION", null,
                "Выставка " + exhibition.getTitle() + (active ? " включена" : " отключена"));
        return toResponse(exhibition);
    }

    private ExhibitionEntity getExhibition(Long id) {
        return exhibitionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Выставка не найдена."));
    }

    private void validateDates(ExhibitionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("Дата окончания выставки не может быть раньше даты начала.");
        }
    }

    private void fill(ExhibitionEntity exhibition, ExhibitionRequest request) {
        exhibition.setTitle(request.title().trim());
        exhibition.setDescription(request.description());
        exhibition.setPhotoUrl(request.photoUrl());
        exhibition.setStartDate(request.startDate());
        exhibition.setEndDate(request.endDate());
        exhibition.setHallNumber(request.hallNumber());
        exhibition.setActive(request.active());
    }

    private ExhibitionResponse toResponse(ExhibitionEntity exhibition) {
        return new ExhibitionResponse(
                exhibition.getId(), exhibition.getTitle(), exhibition.getDescription(), exhibition.getPhotoUrl(),
                exhibition.getStartDate(), exhibition.getEndDate(), exhibition.getHallNumber(),
                exhibition.isActive(), exhibition.getVersion());
    }
}
