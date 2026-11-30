package ru.mirea.museum.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ru.mirea.museum.backend.domain.RoleName;
import ru.mirea.museum.backend.domain.UserAccountEntity;
import ru.mirea.museum.backend.repository.UserAccountRepository;

import java.util.Set;

@Component
public class BootstrapAdmin implements CommandLineRunner {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String name;
    private final String password;

    public BootstrapAdmin(
            UserAccountRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.email}") String email,
            @Value("${app.bootstrap.name}") String name,
            @Value("${app.bootstrap.password}") String password
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.name = name;
        this.password = password;
    }

    // Администратор создаётся только на пустой базе, существующий пароль не перезаписывается.
    @Override
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        UserAccountEntity admin = new UserAccountEntity();
        admin.setName(name);
        admin.setEmail(email.toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRoles(Set.of(RoleName.VIEWER, RoleName.EDITOR, RoleName.ADMIN));
        admin.setActive(true);
        admin.setPasswordChangeRequired(true);
        userRepository.save(admin);
    }
}
