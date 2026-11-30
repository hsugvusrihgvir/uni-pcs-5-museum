package ru.mirea.museum.backend.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.museum.backend.dto.reference.ExhibitionRequest;
import ru.mirea.museum.backend.dto.reference.ExhibitionResponse;
import ru.mirea.museum.backend.dto.reference.VisitorResponse;
import ru.mirea.museum.backend.service.ReferenceService;

import java.util.List;

@RestController
@RequestMapping("/api/references")
public class ReferenceController {

    private final ReferenceService referenceService;

    public ReferenceController(ReferenceService referenceService) {
        this.referenceService = referenceService;
    }

    @GetMapping("/exhibitions")
    public List<ExhibitionResponse> exhibitions() {
        return referenceService.getExhibitions();
    }

    @GetMapping("/visitors")
    public List<VisitorResponse> visitors() {
        return referenceService.getVisitors();
    }

    @PostMapping("/exhibitions")
    @PreAuthorize("hasRole('ADMIN')")
    public ExhibitionResponse create(@Valid @RequestBody ExhibitionRequest request) {
        return referenceService.createExhibition(request);
    }

    @PutMapping("/exhibitions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ExhibitionResponse update(@PathVariable Long id, @Valid @RequestBody ExhibitionRequest request) {
        return referenceService.updateExhibition(id, request);
    }

    @PatchMapping("/exhibitions/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ExhibitionResponse setActive(@PathVariable Long id, @RequestParam boolean value) {
        return referenceService.setExhibitionActive(id, value);
    }
}
