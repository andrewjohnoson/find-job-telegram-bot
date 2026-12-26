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

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        var vacancy = new Vacancy();
        vacancy.setUrl("https://example.com/1");
        var saved = new Vacancy();
        saved.setId(42L);
        saved.setUrl(vacancy.getUrl());
        var vacancies = List.of(vacancy);
        var urls = List.of(vacancy.getUrl());
        when(vacancyRepository.findByUrlIn(urls)).thenReturn(List.of(saved));
        when(userVacancyService.linkVacancies(userId, List.of(saved))).thenReturn(1);

        assertEquals(1, vacancyService.saveNewVacancies(userId, vacancies));

        var order = inOrder(vacancyRepository, userVacancyService);
        order.verify(vacancyRepository).batchInsert(vacancies);
        order.verify(vacancyRepository).findByUrlIn(urls);
        order.verify(userVacancyService).linkVacancies(userId, List.of(saved));
    }
}
