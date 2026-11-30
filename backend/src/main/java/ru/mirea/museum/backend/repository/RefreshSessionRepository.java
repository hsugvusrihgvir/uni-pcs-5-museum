package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.museum.backend.domain.RefreshSessionEntity;

import java.util.Optional;

public interface RefreshSessionRepository extends JpaRepository<RefreshSessionEntity, Long> {

    Optional<RefreshSessionEntity> findByTokenHash(String tokenHash);
}
