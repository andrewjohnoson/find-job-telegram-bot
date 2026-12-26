package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseDispatcher;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.manager.VacancyManager;
import com.zhevlakov.findjobtelegrambot.vacancy.manager.VacancyManagerAnswer;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VacancyDeliveryManagerTest {
    private static final long USER_ID = 42L;
    private final VacancyManager manager = mock(VacancyManager.class);
    private final UserService users = mock(UserService.class);
    private final BotResponseDispatcher dispatcher = mock(BotResponseDispatcher.class);
    private final VacancyUiManager ui = mock(VacancyUiManager.class);
    private final VacancyDeliveryManager delivery = new VacancyDeliveryManager(manager, users, dispatcher, ui);

    private void stubSearch(int count, boolean providerFailed) {
        List<String> errors = providerFailed ? List.of("Provider timeout") : List.of();
        when(manager.fetch(USER_ID)).thenReturn(new VacancyManagerAnswer(count, errors));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void notifiesAboutNewVacanciesEvenIfOneProviderFails(boolean providerFailed) {
        stubSearch(7, providerFailed);
        when(users.isSearching(USER_ID)).thenReturn(true);
        var suggestion = List.of(BotResponse.post(USER_ID, "Найдено 7 вакансий"));
        when(ui.suggestToOutputVacancies(USER_ID, 7)).thenReturn(suggestion);

        delivery.searchAndNotify(USER_ID);

        verify(manager).fetch(USER_ID);
        verify(dispatcher).sendResponses(suggestion);
        verifyNoMoreInteractions(dispatcher);
        verify(ui, never()).outputVacancies(anyLong());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void backgroundSearchIsSilentWithoutNewVacancies(boolean providerFailed) {
        stubSearch(0, providerFailed);
        when(users.isSearching(USER_ID)).thenReturn(true);

        delivery.searchAndNotify(USER_ID);

        verify(manager).fetch(USER_ID);
        verifyNoInteractions(ui, dispatcher);
    }

    @Test
    void checksSubscriptionAfterFetchBeforeNotifying() {
        stubSearch(5, false);
        when(users.isSearching(USER_ID)).thenReturn(false);

        delivery.searchAndNotify(USER_ID);

        var order = inOrder(manager, users);
        order.verify(manager).fetch(USER_ID);
        order.verify(users).isSearching(USER_ID);
        verifyNoInteractions(ui, dispatcher);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void manualSearchReturnsVacanciesDirectlyEvenIfOneProviderFails(boolean providerFailed) {
        stubSearch(7, providerFailed);
        var page = List.of(BotResponse.newVacancy(USER_ID, "Java", null, 10L));
        when(ui.outputVacancies(USER_ID)).thenReturn(page);

        assertEquals(page, delivery.searchAndShow(USER_ID));

        verify(manager).fetch(USER_ID);
        verify(ui).outputVacancies(USER_ID);
        verifyNoMoreInteractions(ui);
        verifyNoInteractions(dispatcher);
    }

    @Test
    void manualSearchReportsEmptyResultWithoutProviderErrors() {
        stubSearch(0, false);

        var responses = delivery.searchAndShow(USER_ID);

        assertEquals(1, responses.size());
        assertEquals(USER_ID, responses.getFirst().chatId());
        String text = responses.getFirst().text().replace("<b>", "").replace("</b>", "");
        assertTrue(text.contains("не были найдены"), text);
        verify(manager).fetch(USER_ID);
        verifyNoInteractions(ui, dispatcher);
    }

    @Test
    void manualSearchReportsFailureWithoutExposingProviderDetails() {
        stubSearch(0, true);

        var responses = delivery.searchAndShow(USER_ID);

        assertEquals(List.of(BotResponse.error(USER_ID,
                "При сборке вакансий произошла ошибка. Попробуйте позже.")), responses);
        verify(manager).fetch(USER_ID);
        verifyNoInteractions(ui, dispatcher);
    }
}
