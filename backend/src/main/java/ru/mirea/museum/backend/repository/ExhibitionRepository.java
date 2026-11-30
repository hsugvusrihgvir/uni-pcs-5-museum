package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.museum.backend.domain.ExhibitionEntity;

import java.util.List;

public interface ExhibitionRepository extends JpaRepository<ExhibitionEntity, Long> {

    List<ExhibitionEntity> findAllByOrderByTitleAsc();
}
