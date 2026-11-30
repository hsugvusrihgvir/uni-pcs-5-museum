package ru.mirea.museum.backend.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.museum.backend.domain.UserAccountEntity;
import ru.mirea.museum.backend.dto.admin.CreateUserRequest;
import ru.mirea.museum.backend.dto.admin.UserRequest;
import ru.mirea.museum.backend.dto.admin.UserResponse;
import ru.mirea.museum.backend.error.BusinessException;
import ru.mirea.museum.backend.error.EntityNotFoundException;
import ru.mirea.museum.backend.repository.UserAccountRepository;

@Service
public class AdminUserService {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminUserService(
            UserAccountRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Пользователь с таким email уже существует.");
        }
        UserAccountEntity user = new UserAccountEntity();
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        user.setRoles(request.roles());
        user.setActive(true);
        user.setPasswordChangeRequired(true);
        userRepository.save(user);
        auditService.record("USER_CREATED", "USER", null, "Создан пользователь " + user.getEmail());
        return toResponse(user);
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        UserAccountEntity user = getById(id);
        userRepository.findByEmailIgnoreCase(request.email())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BusinessException("Пользователь с таким email уже существует.");
                });
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setRoles(request.roles());
        user.setActive(request.active());
        userRepository.save(user);
        auditService.record("USER_UPDATED", "USER", null, "Изменён пользователь " + user.getEmail());
        return toResponse(user);
    }

    @Transactional
    public void resetPassword(Long id, String temporaryPassword) {
        UserAccountEntity user = getById(id);
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setPasswordChangeRequired(true);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);
        auditService.record("USER_PASSWORD_RESET", "USER", null, "Сброшен пароль " + user.getEmail());
    }

    private UserAccountEntity getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден."));
    }

    private UserResponse toResponse(UserAccountEntity user) {
        return new UserResponse(
                user.getId(), user.getName(), user.getEmail(), user.getRoles(),
                user.isActive(), user.isPasswordChangeRequired());
    }
}
