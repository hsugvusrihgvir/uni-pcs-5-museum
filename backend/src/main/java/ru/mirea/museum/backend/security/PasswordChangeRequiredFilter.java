package ru.mirea.museum.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mirea.museum.backend.repository.UserAccountRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Component
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    private final UserAccountRepository userRepository;
    private final ObjectMapper objectMapper;

    public PasswordChangeRequiredFilter(UserAccountRepository userRepository, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && requiresPasswordChange(authentication.getName())
                && !isAllowedPath(request.getRequestURI())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "timestamp", LocalDateTime.now().toString(),
                    "status", 403,
                    "message", "Сначала необходимо заменить временный пароль."));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean requiresPasswordChange(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(user -> user.isPasswordChangeRequired())
                .orElse(false);
    }

    private boolean isAllowedPath(String path) {
        return path.equals("/api/auth/me")
                || path.equals("/api/auth/change-password")
                || path.equals("/api/auth/logout");
    }
}
