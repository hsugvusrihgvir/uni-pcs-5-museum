package ru.mirea.museum.backend.security;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import ru.mirea.museum.backend.dto.auth.ChangePasswordRequest;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsShortPassword() {
        ChangePasswordRequest request = new ChangePasswordRequest("old-password", "short");

        assertThat(validator.validate(request))
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("newPassword"));
    }
}
