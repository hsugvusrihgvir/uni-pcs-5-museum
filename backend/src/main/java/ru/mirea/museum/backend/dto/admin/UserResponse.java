package ru.mirea.museum.backend.dto.admin;

import ru.mirea.museum.backend.domain.RoleName;

import java.util.Set;

public record UserResponse(
        Long id,
        String name,
        String email,
        Set<RoleName> roles,
        boolean active,
        boolean passwordChangeRequired
) {
}
