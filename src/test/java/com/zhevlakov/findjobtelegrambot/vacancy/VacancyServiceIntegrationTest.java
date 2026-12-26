package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import com.zhevlakov.findjobtelegrambot.user.vacancy.repository.UserVacancyRepository;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.repository.VacancyRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@Import({VacancyService.class, UserVacancyService.class, UserService.class})
class VacancyServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @Autowired
    private VacancyService vacancyService;

    @Autowired
    private UserService userService;

    @Autowired
    private VacancyRepository vacancyRepository;

    @Autowired
    private UserVacancyRepository userVacancyRepository;

    @Autowired
    private EntityManager entityManager;

    // проверяет сохранение одной и той же вакансии один раз
    // и факт наличия корректного количества связей ваканасии с пользователем
    @Test
    void shouldSaveVacancyOnceAndLinkItToBothUsers() {
        Long firstUserId = 1L;
        Long secondUserId = 2L;
        userService.createNewUser(firstUserId, "test1");
        userService.createNewUser(secondUserId, "test2");

        String vacancyUrl = "https://example.com/vacancies/1";
        Vacancy originalVacancy = createVacancy(vacancyUrl);

        entityManager.flush();

        vacancyService.saveNewVacancies(firstUserId, List.of(originalVacancy));
        vacancyService.saveNewVacancies(firstUserId, List.of(createVacancy(vacancyUrl)));
        vacancyService.saveNewVacancies(secondUserId, List.of(createVacancy(vacancyUrl)));

        entityManager.flush();
        entityManager.clear();

        List<Vacancy> savedVacancies = vacancyRepository.findAll();
        assertEquals(1, savedVacancies.size());

        Vacancy savedVacancy = savedVacancies.getFirst();
        assertEquals(vacancyUrl, savedVacancy.getUrl());
        assertNotNull(savedVacancy.getId());

        List<UserVacancy> userVacancies = userVacancyRepository.findAll();
        assertEquals(2, userVacancies.size());

        List<Long> actualUserIds = userVacancies.stream()
                .map(userVacancy -> userVacancy.getUser().getUserId())
                .sorted()
                .toList();
        assertEquals(List.of(firstUserId, secondUserId), actualUserIds);

        for (UserVacancy userVacancy : userVacancies) {
            assertEquals(savedVacancy.getId(), userVacancy.getVacancy().getId());
        }
    }

    private Vacancy createVacancy(String url) {
        return new Vacancy(
                null,
                "Junior Java Developer",
                "Разработка REST API на Spring Boot",
                "TechCorp",
                "Minsk",
                "FULL",
                "NO_EXPERIENCE",
                "1500 USD",
                "REMOTE",
                url,
                LocalDateTime.now(),
                null
        );
    }
}
