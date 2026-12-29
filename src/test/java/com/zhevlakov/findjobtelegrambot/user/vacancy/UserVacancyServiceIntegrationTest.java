package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.repository.UserVacancyRepository;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryService;
import com.zhevlakov.findjobtelegrambot.vacancy.repository.VacancyRepository;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Testcontainers
@Import({UserVacancyService.class, UserService.class, VacancyDeliveryService.class})
public class UserVacancyServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @Autowired
    private UserVacancyService userVacancyService;

    @Autowired
    private VacancyDeliveryService vacancyDeliveryService;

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
        List<UserVacancy> firstUserVacancyList = userVacancyService.findUnviewedVacancies(userId1);
        List<UserVacancy> secondUserVacancyList = userVacancyService.findUnviewedVacancies(userId2);

        assertEquals(0, firstUserVacancyList.size());
        assertEquals(1, secondUserVacancyList.size());
    }

    @Test
    void shouldReturnNewestUnviewedVacanciesAndAdvanceOnlyAfterDelivery() {
        Long userId = 1L;
        Long otherUserId = 2L;
        int vacancyLimit = 5;

        UserEntity user = userService.createNewUser(userId, "test1");
        UserEntity otherUser = userService.createNewUser(otherUserId, "test2");

        assertEquals(2, userRepository.count());

        LocalDateTime date = LocalDateTime.of(2026, 12, 19, 12, 0);

        List<Long> expectedIds = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            UserVacancy uv = saveUserVacancy(user, VacancyStatus.FREE, false, date.minusDays(i));
            expectedIds.add(uv.getId());
        }

        Long viewedId = saveUserVacancy(user, VacancyStatus.FREE, true, date.plusDays(1)).getId();

        Long hiddenId = saveUserVacancy(user, VacancyStatus.HIDDEN, false, date.plusDays(3)).getId();

        Long otherUserVacancyId = saveUserVacancy(otherUser, VacancyStatus.FREE, false, date.plusDays(5)).getId();

        assertEquals(9, userVacancyRepository.count());

        entityManager.flush();
        entityManager.clear();

        List<Long> firstPage = unviewedIds(userId);
        assertEquals(expectedIds.subList(0, vacancyLimit), firstPage);

        entityManager.flush();
        entityManager.clear();
        assertEquals(firstPage, unviewedIds(userId));

        for (Long userVacancyId : firstPage) {
            assertTrue(vacancyDeliveryService.sendNewVacancy(userVacancyId, () -> true));
        }

        assertEquals(List.of(expectedIds.getLast()), unviewedIds(userId));
        firstPage.forEach(id -> assertTrue(userVacancyRepository.findById(id).orElseThrow().getViewed()));
        assertTrue(userVacancyRepository.findById(viewedId).orElseThrow().getViewed());
        assertFalse(userVacancyRepository.findById(hiddenId).orElseThrow().getViewed());
        assertFalse(userVacancyRepository.findById(otherUserVacancyId).orElseThrow().getViewed());
    }

    @Test
    void shouldKeepFailedVacancyUnviewedUntilSuccessfulRetry() {
        var user = userService.createNewUser(1L, "test");
        var id = saveUserVacancy(user, VacancyStatus.FREE, false, LocalDateTime.now()).getId();
        entityManager.flush();
        entityManager.clear();

        assertFalse(vacancyDeliveryService.sendNewVacancy(id, () -> false));
        assertEquals(List.of(id), unviewedIds(user.getUserId()));

        assertTrue(vacancyDeliveryService.sendNewVacancy(id, () -> true));
        assertTrue(unviewedIds(user.getUserId()).isEmpty());
        assertTrue(userVacancyRepository.findById(id).orElseThrow().getViewed());
    }

    @Test
    void shouldDeleteOnlyOldNonFavouriteLinksAndKeepSharedVacancy() {
        var user = userService.createNewUser(1L, "first");
        var other = userService.createNewUser(2L, "second");
        var old = LocalDateTime.now().minusDays(31);
        var shared = saveUserVacancy(user, VacancyStatus.FREE, false, old);
        var favourite = userVacancyRepository.save(new UserVacancy(
                null, other, shared.getVacancy(), VacancyStatus.FAVOURITE, true));
        saveUserVacancy(other, VacancyStatus.HIDDEN, true, old);
        var recent = saveUserVacancy(user, VacancyStatus.FREE, true, LocalDateTime.now().minusDays(29));
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, userVacancyService.deleteOlderThan(30));
        entityManager.clear();
        assertEquals(0, userVacancyService.deleteOlderThan(30));
        assertEquals(List.of(favourite.getId(), recent.getId()), userVacancyRepository.findAll().stream()
                .map(UserVacancy::getId).sorted().toList());
        assertEquals(3, vacancyRepository.count());
    }

    @Test
    void shouldKeepLinksAtCutoffAndWithoutPublicationDate() {
        var user = userService.createNewUser(1L, "first");
        var cutoff = LocalDateTime.of(2025, 1, 1, 12, 0);
        saveUserVacancy(user, VacancyStatus.FREE, false, cutoff.minusSeconds(1));
        var atCutoff = saveUserVacancy(user, VacancyStatus.FREE, false, cutoff);
        var undated = saveUserVacancy(user, VacancyStatus.FREE, false, null);
        entityManager.flush();
        entityManager.clear();

        assertEquals(1, userVacancyRepository.deleteOlderThan(cutoff));
        entityManager.clear();
        assertEquals(List.of(atCutoff.getId(), undated.getId()), userVacancyRepository.findAll().stream()
                .map(UserVacancy::getId).sorted().toList());
    }

    private List<Long> unviewedIds(Long userId) {
        return userVacancyService.findUnviewedVacancies(userId).stream()
                .map(UserVacancy::getId)
                .toList();
    }

    private UserVacancy saveUserVacancy(UserEntity user, VacancyStatus status, Boolean isViewed, LocalDateTime publicationDate) {
        Vacancy vacancy = new Vacancy();
        vacancy.setTitle("Java Developer");
        vacancy.setCompany("BigTech");
        vacancy.setPublicationDate(publicationDate);
        vacancy.setUrl("https://example.com/" + UUID.randomUUID());

        vacancy = vacancyRepository.save(vacancy);

        return userVacancyRepository.save(
                new UserVacancy(null, user, vacancy, status, isViewed));
    }

}
