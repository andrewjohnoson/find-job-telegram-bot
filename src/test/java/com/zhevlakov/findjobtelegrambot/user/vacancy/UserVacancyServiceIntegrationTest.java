package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyRepository;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;

@DataJpaTest
@Testcontainers
@Import({UserVacancyService.class, UserService.class})
public class UserVacancyServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @Autowired
    private UserVacancyService userVacancyService;

    @Autowired
    private UserVacancyRepository userVacancyRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VacancyRepository vacancyRepository;

    @Autowired
    private EntityManager entityManager;

    // проверяет, что уже существующие вакансии корректно сохраняются
    @Test
    void shouldCorrectlyLinkVacancies() {
        Long userId = 1L;
        userService.createNewUser(userId, "test");

        assertEquals(1, userRepository.count());

        Vacancy vacancy1 = new Vacancy(
                null,
                "Junior Java Developer",
                "Разработка REST API на Spring Boot",
                "TechCorp",
                "Minsk",
                "FULL",
                "NO_EXPERIENCE",
                "1500 USD",
                "REMOTE",
                "https://example.com/vacancies/1",
                LocalDateTime.now(),
                null
        );

        Vacancy vacancy2 = new Vacancy(
                null,
                "Middle Java Developer",
                "Разработка микросервисов на Java",
                "SoftTech",
                "Warsaw",
                "FULL",
                "FROM_1_TO_3",
                "3000 USD",
                "HYBRID",
                "https://example.com/vacancies/2",
                LocalDateTime.now(),
                null
        );

        List<Vacancy> vacancyList = List.of(vacancy1, vacancy2);
        vacancyRepository.saveAll(vacancyList);

        userVacancyService.linkVacancies(userId, List.of(vacancy1));
        userVacancyService.linkVacancies(userId, vacancyList);

        entityManager.flush();
        entityManager.clear();

        List<Long> existedIds = vacancyList.stream()
                .map(Vacancy::getId)
                .sorted()
                .toList();

        List<Long> actualIds = userVacancyRepository.findAll()
                .stream()
                .map(uv -> uv.getVacancy().getId())
                .sorted()
                .toList();

        assertEquals(existedIds, actualIds);
    }

    // проверяет, что не возвращаются скрытые вакансии
    @Test
    void shouldNotReturnHiddenVacancy() {
        Long userId1 = 1L;
        Long userId2 = 2L;

        userService.createNewUser(userId1, "test1");
        userService.createNewUser(userId2, "test2");

        assertEquals(2, userRepository.count());

        Vacancy vacancy = new Vacancy(
                null,
                "Junior Java Developer",
                "Разработка REST API на Spring Boot",
                "TechCorp",
                "Minsk",
                "FULL",
                "NO_EXPERIENCE",
                "1500 USD",
                "REMOTE",
                "https://example.com/vacancies/1",
                LocalDateTime.now(),
                null
        );

        vacancyRepository.save(vacancy);

        userVacancyService.linkVacancies(userId1, List.of(vacancy));
        userVacancyService.linkVacancies(userId2, List.of(vacancy));

        Long vacancyId = vacancy.getId();

        userVacancyService.changeVacancyStatus(userId1, vacancyId, VacancyStatus.HIDDEN);
        List<UserVacancy> firstUserVacancyList = userVacancyService.getNewUserVacancies(userId1);
        List<UserVacancy> secondUserVacancyList = userVacancyService.getNewUserVacancies(userId2);

        assertEquals(0, firstUserVacancyList.size());
        assertEquals(1, secondUserVacancyList.size());
    }

}
