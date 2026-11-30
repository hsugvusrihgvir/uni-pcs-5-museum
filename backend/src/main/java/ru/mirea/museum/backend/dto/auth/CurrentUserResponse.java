package ru.mirea.museum.backend.dto.auth;

import ru.mirea.museum.backend.domain.RoleName;

import java.util.Set;

public record CurrentUserResponse(
        Long id,
        String name,
        String email,
        Set<RoleName> roles,
        boolean passwordChangeRequired
) {
}
