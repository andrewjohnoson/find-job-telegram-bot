package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.repository.UserVacancyRepository;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserVacancyServiceTest {

    @Mock
    private UserVacancyRepository userVacancyRepository;

    @Mock
    private UserService userService;

    @Captor
    ArgumentCaptor<List<UserVacancy>> userVacancyCaptor;

    private UserVacancyService userVacancyService;

    @BeforeEach
    void setUp() {
        userVacancyService = new UserVacancyService(
                userVacancyRepository,
                userService
        );
    }

    @Test
    void shouldNotLinkExitedVacancies() {
        Long userId = 1L;
        UserEntity user = new UserEntity(userId, null, null, null);
        List<Vacancy> vacancies = List.of(
                new Vacancy(1L, "null", "...", "...", "Minsk",
                        null, null, null, null, "", LocalDateTime.now(), LocalDateTime.now()),
                new Vacancy(2L, "null", "...", "...", "Minsk",
                        null, null, null, null, "", LocalDateTime.now(), LocalDateTime.now()),
                new Vacancy(3L, "null", "...", "...", "Minsk",
                        null, null, null, null, "", LocalDateTime.now(), LocalDateTime.now())
                );
        List<Long> vacancyIds = List.of(1L, 2L, 3L);

        List<UserVacancy> userVacancyList = vacancies.stream()
                    .map(vacancy -> new UserVacancy(null, user, vacancy, null, null))
                    .toList();

        when(userVacancyRepository.findExistingVacancies(userId, vacancyIds))
                .thenReturn(userVacancyList);

        when(userService.getUserById(userId)).thenReturn(
                new UserEntity(1L, null, null, null));

        userVacancyService.linkVacancies(userId, vacancies);

        verify(userVacancyRepository, never()).saveAll(any());
    }

    // Проверяет, сохраняются ли новые вакансии и не сохраняются существующие
    @Test
    void shouldSaveOnlyNewVacancies() {
        Long userId = 1L;
        Long testVacancyId = 2L;
        Integer expectedSize = 1;

        Vacancy vacancy1 = new Vacancy(1L, "title1", "descr1", "company1", "city1", null,
                null, null, null, null, LocalDateTime.now(), LocalDateTime.now());
        Vacancy vacancy2 = new Vacancy(testVacancyId, "title2", "descr2", "company2", "city2", null,
                null, null, null, null, LocalDateTime.now(), LocalDateTime.now());

        List<Vacancy> vacancyList = List.of(vacancy1, vacancy2);

        UserEntity user = new UserEntity(userId, null, null, null);
        List<Long> vacancyIds = List.of(1L, 2L);

        UserVacancy existingUserVacancy = new UserVacancy(null, user, vacancy1, null, null);

        when(userVacancyRepository.findExistingVacancies(userId, vacancyIds)).thenReturn(List.of(existingUserVacancy));
        when(userService.getUserById(userId)).thenReturn(user);

        userVacancyService.linkVacancies(userId, vacancyList);

        verify(userVacancyRepository).saveAll(userVacancyCaptor.capture());

        List<UserVacancy> userVacancyListArgument = userVacancyCaptor.getValue();
        UserVacancy userVacancy = userVacancyListArgument.getFirst();
        assertEquals(expectedSize, userVacancyListArgument.size());
        assertEquals(testVacancyId, userVacancy.getVacancy().getId());
        assertEquals(userId, userVacancy.getUser().getUserId());
        assertEquals(false, userVacancy.getViewed());
        assertEquals(VacancyStatus.FREE, userVacancy.getStatus());
    }



}