package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.museum.backend.domain.VisitorEntity;

public interface VisitorRepository extends JpaRepository<VisitorEntity, Long> {
}
