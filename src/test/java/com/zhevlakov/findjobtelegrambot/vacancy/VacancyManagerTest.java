package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.vacancy.manager.VacancyManager;
import com.zhevlakov.findjobtelegrambot.vacancy.provider.VacancyProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VacancyManagerTest {
    @Mock
    private VacancyProvider remotiveVacancyProvider;
    @Mock
    private VacancyProvider arbeitnowVacancyProvider;
    @Mock
    private VacancyMapper vacancyMapper;
    @Mock
    private VacancySyncService vacancySyncService;
    @Mock
    private VacancyFilter vacancyFilter;

    private VacancyManager vacancyManager;

    @BeforeEach
    void setUp() {
        vacancyManager = new VacancyManager(
                vacancySyncService,
                vacancyMapper,
                vacancyFilter,
                List.of(remotiveVacancyProvider, arbeitnowVacancyProvider)
        );
    }

    // Проверка: работает многопоточность
    @Test
    void shouldFetchInParallel_AndSyncBoth() {
        Long userId = 1L;
        when(remotiveVacancyProvider.fetch(userId)).
                thenAnswer(_ -> {
                    Thread.sleep(500);
                    return List.of(new VacancyDto(null, null, null, null, null, null, null));
                }
        );

        when(arbeitnowVacancyProvider.fetch(userId)).
                thenAnswer(_ -> {
                    Thread.sleep(500);
                    return List.of(new VacancyDto(null, null, null, null, null, null, null));
                });

        when(vacancyMapper.toDomain(anyList())).thenReturn(List.of(new Vacancy()));

        assertTimeout(Duration.ofMillis(800), () -> {
            vacancyManager.fetch(userId);
        });

        verify(vacancySyncService, times(2)).syncWithDatabase(eq(userId), anyList());
    }

    // Проверка: работает, когда провайдер выкидывает исключение
    @Test
    void shouldNotFail_WhenProviderReturnsException() {
        Long userId = 1L;
        when(remotiveVacancyProvider.fetch(userId)).thenThrow(new RuntimeException("Сайт упал."));
        when(arbeitnowVacancyProvider.fetch(userId)).thenAnswer(_ ->
                List.of(new VacancyDto(null, null, null, null, null, null, null)));

        when(vacancyMapper.toDomain(anyList())).thenReturn(List.of(new Vacancy()));

        assertDoesNotThrow(() -> vacancyManager.fetch(userId));

        verify(vacancySyncService, times(1)).syncWithDatabase(eq(userId), anyList());
    }

    // Проверка: не создаётся нагрузка конвертацией в сущность Vacancy и сохранением в БД,
    // если список пуст
    @Test
    void shouldNotCallDatabase_WhenProviderReturnsEmptyList() {
        Long userId = 1L;

        when(remotiveVacancyProvider.fetch(userId)).thenReturn(Collections.emptyList());
        when(arbeitnowVacancyProvider.fetch(userId)).thenReturn(Collections.emptyList());

        vacancyManager.fetch(userId);

        verify(vacancyMapper, never()).toDomain(anyList());
        verify(vacancySyncService, never()).syncWithDatabase(eq(userId), anyList());
    }

    // Проверяет, что фильтрация работает корректно и если вакансию выкинута, то она и не попадёт в метод маппера
    @Test
    void shouldReturnSecondVacancy() {
        Long userId = 1L;

        VacancyDto vacancyDto1 = new VacancyDto("title1", "url1", "company1", "description1",
                "salary1", null, null);
        VacancyDto vacancyDto2 = new VacancyDto("title2", "url2", "company2", "description2",
                    "salary2", null, null);

        List<VacancyDto> vacancyDtoList = List.of(vacancyDto1, vacancyDto2);

        when(remotiveVacancyProvider.fetch(userId)).
                thenReturn(vacancyDtoList);
        when(arbeitnowVacancyProvider.fetch(userId)).thenReturn(List.of());

        when(vacancyFilter.filterVacancy(vacancyDtoList, null, userId)).
                thenReturn(List.of(vacancyDto2));

        Vacancy vacancy2 = new Vacancy();
        when(vacancyMapper.toDomain(List.of(vacancyDto2))).thenReturn(List.of(vacancy2));

        vacancyManager.fetch(userId);

        verify(vacancyMapper).toDomain(List.of(vacancyDto2));
        verify(vacancySyncService).syncWithDatabase(userId, List.of(vacancy2));
    }

    // Проверяет, что если провайдер выкидывает исключение, то данные других провайдеров сохраняются
    @Test
    void shouldWorkCorrect_WhenHasException() {
        Long userId = 1L;

        VacancyDto dto = new VacancyDto("title1", "url1", "company1", "description1",
                "salary1", null, null);

        List<VacancyDto> dtoList = List.of(dto);

        when(remotiveVacancyProvider.fetch(userId)).thenThrow(new RuntimeException("Провайдер не сработал."));
        when(arbeitnowVacancyProvider.fetch(userId)).thenReturn(dtoList);

        when(vacancyFilter.filterVacancy(dtoList, null, userId)).
                thenReturn(dtoList);

        Vacancy vacancy = new Vacancy();
        when(vacancyMapper.toDomain(dtoList)).thenReturn(List.of(vacancy));

        vacancyManager.fetch(userId);

        verify(vacancySyncService).syncWithDatabase(userId, List.of(vacancy));
    }

    // Проверяет, что фильтер не вызывается, когда провайдер возвращает пустой список
    @Test
    void shouldNotCallFilterAndMapperAndSavingWhenEmpty() {
        Long userId = 1L;

        when(arbeitnowVacancyProvider.fetch(userId)).thenReturn(Collections.emptyList());
        when(remotiveVacancyProvider.fetch(userId)).thenReturn(Collections.emptyList());

        vacancyManager.fetch(userId);

        verify(vacancyFilter, never()).filterVacancy(anyList(), eq(null), eq(userId));
        verify(vacancyMapper, never()).toDomain(anyList());
        verify(vacancySyncService, never()).syncWithDatabase(eq(userId), anyList());
    }

}