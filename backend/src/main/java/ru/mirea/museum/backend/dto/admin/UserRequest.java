package ru.mirea.museum.backend.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import ru.mirea.museum.backend.domain.RoleName;

import java.util.Set;

public record UserRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Email String email,
        @NotEmpty Set<RoleName> roles,
        boolean active
) {
}
