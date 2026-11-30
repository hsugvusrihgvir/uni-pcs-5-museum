package ru.mirea.museum.backend.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import ru.mirea.museum.backend.domain.RoleName;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 10, max = 100) String temporaryPassword,
        @NotEmpty Set<RoleName> roles
) {
}
