package ru.mirea.museum.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.museum.backend.domain.UserAccountEntity;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, Long> {

    Optional<UserAccountEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
