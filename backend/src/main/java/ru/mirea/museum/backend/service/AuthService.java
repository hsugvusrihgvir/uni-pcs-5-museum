package ru.mirea.museum.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.museum.backend.domain.RefreshSessionEntity;
import ru.mirea.museum.backend.domain.UserAccountEntity;
import ru.mirea.museum.backend.dto.auth.ChangePasswordRequest;
import ru.mirea.museum.backend.dto.auth.CurrentUserResponse;
import ru.mirea.museum.backend.dto.auth.LoginRequest;
import ru.mirea.museum.backend.dto.auth.TokenResponse;
import ru.mirea.museum.backend.error.BusinessException;
import ru.mirea.museum.backend.repository.RefreshSessionRepository;
import ru.mirea.museum.backend.repository.UserAccountRepository;
import ru.mirea.museum.backend.security.JwtService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;

    private final UserAccountRepository userRepository;
    private final RefreshSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final long refreshDays;

    public AuthService(
            UserAccountRepository userRepository,
            RefreshSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            @Value("${app.jwt.refresh-days}") long refreshDays
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        UserAccountEntity user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BusinessException("Неверный логин или пароль."));

        if (!user.isActive()) {
            throw new BusinessException("Учётная запись отключена.");
        }
        if (user.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
            throw new BusinessException("Учётная запись временно заблокирована после неудачных попыток входа.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
            userRepository.save(user);
            throw new BusinessException("Неверный логин или пароль.");
        }

        user.setFailedLoginAttempts(0);
        userRepository.save(user);
        auditService.recordAs(user.getEmail(), "LOGIN", "USER", null, "Выполнен вход в систему");
        return createTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        RefreshSessionEntity session = sessionRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> new BusinessException("Refresh-токен недействителен."));

        if (session.isRevoked() || session.getExpiresAt().isBefore(Instant.now()) || !session.getUser().isActive()) {
            throw new BusinessException("Refresh-сессия завершена.");
        }

        session.setRevoked(true);
        sessionRepository.save(session);
        return createTokens(session.getUser());
    }

    @Transactional
    public void logout(String refreshToken) {
        sessionRepository.findByTokenHash(hash(refreshToken)).ifPresent(session -> {
            session.setRevoked(true);
            sessionRepository.save(session);
        });
        auditService.record("LOGOUT", "USER", null, "Выполнен выход из системы");
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(String email) {
        UserAccountEntity user = getUser(email);
        return new CurrentUserResponse(
                user.getId(), user.getName(), user.getEmail(), user.getRoles(), user.isPasswordChangeRequired());
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        UserAccountEntity user = getUser(email);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Текущий пароль указан неверно.");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BusinessException("Новый пароль должен отличаться от текущего.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangeRequired(false);
        userRepository.save(user);
        auditService.record("PASSWORD_CHANGED", "USER", null, "Пользователь изменил пароль");
    }

    private TokenResponse createTokens(UserAccountEntity user) {
        String refreshToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshSessionEntity session = new RefreshSessionEntity();
        session.setTokenHash(hash(refreshToken));
        session.setUser(user);
        session.setExpiresAt(Instant.now().plus(refreshDays, ChronoUnit.DAYS));
        sessionRepository.save(session);

        return new TokenResponse(
                jwtService.createAccessToken(user),
                refreshToken,
                jwtService.getAccessSeconds(),
                user.isPasswordChangeRequired());
    }

    private UserAccountEntity getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException("Пользователь не найден."));
    }

    private String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен.", exception);
        }
    }
}
