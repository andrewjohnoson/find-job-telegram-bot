package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
}