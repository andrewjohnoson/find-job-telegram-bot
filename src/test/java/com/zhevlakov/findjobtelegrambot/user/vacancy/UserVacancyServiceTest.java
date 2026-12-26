package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.repository.UserVacancyRepository;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveRetentionBeforeDeleting(int days) {
        assertThrows(IllegalArgumentException.class, () -> userVacancyService.deleteOlderThan(days));
        verifyNoInteractions(userVacancyRepository);
    }

    @Test
    void shouldUseConfiguredCutoffAndReturnDeletedCount() {
        when(userVacancyRepository.deleteOlderThan(any())).thenReturn(3);
        var earliest = LocalDateTime.now().minusDays(17);
        int deleted = userVacancyService.deleteOlderThan(17);
        var latest = LocalDateTime.now().minusDays(17);

        assertEquals(3, deleted);
        verify(userVacancyRepository).deleteOlderThan(argThat(cutoff ->
                !cutoff.isBefore(earliest) && !cutoff.isAfter(latest)));
    }

    @Test
    void shouldReportZeroWhenAllLinksAlreadyExist() {
        var user = new UserEntity(1L, null, null, null);
        when(userService.getUserById(1L)).thenReturn(user);
        when(userVacancyRepository.batchInsert(anyList())).thenReturn(0);

        assertEquals(0, userVacancyService.linkVacancies(1L, List.of(new Vacancy())));
        verify(userVacancyRepository).batchInsert(anyList());
    }

    @Test
    void shouldSubmitAllLinksAndCountOnlyInsertedOnes() {
        var user = new UserEntity(1L, null, null, null);
        var vacancies = List.of(new Vacancy(), new Vacancy());
        when(userService.getUserById(1L)).thenReturn(user);
        when(userVacancyRepository.batchInsert(anyList())).thenReturn(1);

        assertEquals(1, userVacancyService.linkVacancies(1L, vacancies));

        verify(userVacancyRepository).batchInsert(userVacancyCaptor.capture());
        var links = userVacancyCaptor.getValue();
        assertEquals(vacancies, links.stream().map(UserVacancy::getVacancy).toList());
        for (var link : links) {
            assertSame(user, link.getUser());
            assertFalse(link.getViewed());
            assertEquals(VacancyStatus.FREE, link.getStatus());
        }
    }
}
