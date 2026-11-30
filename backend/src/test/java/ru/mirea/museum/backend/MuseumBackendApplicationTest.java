package ru.mirea.museum.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.mirea.museum.backend.repository.AuditEventRepository;
import ru.mirea.museum.backend.repository.BookingNoteRepository;
import ru.mirea.museum.backend.repository.BookingRepository;
import ru.mirea.museum.backend.repository.ExhibitionRepository;
import ru.mirea.museum.backend.repository.RefreshSessionRepository;
import ru.mirea.museum.backend.repository.UserAccountRepository;
import ru.mirea.museum.backend.repository.VisitorRepository;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration"
)
class MuseumBackendApplicationTest {

    @MockitoBean
    private BookingRepository bookingRepository;
    @MockitoBean
    private VisitorRepository visitorRepository;
    @MockitoBean
    private ExhibitionRepository exhibitionRepository;
    @MockitoBean
    private BookingNoteRepository noteRepository;
    @MockitoBean
    private UserAccountRepository userRepository;
    @MockitoBean
    private RefreshSessionRepository sessionRepository;
    @MockitoBean
    private AuditEventRepository auditRepository;

    @Test
    void contextLoads() {
    }
}
