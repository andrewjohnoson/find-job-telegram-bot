package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.repository.VacancyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VacancyServiceTest {
    @Mock
    private VacancyRepository vacancyRepository;
    @Mock
    private UserVacancyService userVacancyService;

    private VacancyService vacancyService;

    @BeforeEach
    void setUp() {
        vacancyService = new VacancyService(
                vacancyRepository, userVacancyService
        );
    }

    @Test
    void shouldNotCallRepository_WhenEmptyListPassed() {
        Long userId = 1L;
        List<Vacancy> emptyList = Collections.emptyList();

        vacancyService.saveNewVacancies(userId, emptyList);

        verifyNoInteractions(vacancyRepository);
    }

    @Test
    void shouldSaveNewVacancies_AndLinkToUser() {
        Long userId = 1L;
        List<Vacancy> vacancies = List.of(
                new Vacancy(),
                new Vacancy(),
                new Vacancy()
        );

        vacancyService.saveNewVacancies(userId, vacancies);

        verify(vacancyRepository, times(1)).saveAll(any());
    }



}