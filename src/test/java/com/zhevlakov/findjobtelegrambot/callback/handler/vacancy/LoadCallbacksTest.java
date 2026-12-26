package com.zhevlakov.findjobtelegrambot.callback.handler.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.CallbackContent;
import com.zhevlakov.findjobtelegrambot.callback.CallbackHandler;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class LoadCallbacksTest {
    private final UserService users = mock(UserService.class);
    private final VacancyUiManager ui = mock(VacancyUiManager.class);
    private final LoadCallbackHandler load = new LoadCallbackHandler(users, ui);
    private final LoadMoreCallbackHandler more = new LoadMoreCallbackHandler(ui, users);

    private List<BotResponse> click(CallbackHandler handler, FsmStates state) {
        when(users.getUserById(1L)).thenReturn(new UserEntity(1L, null, state, null));
        var code = handler.queryCode().inlineButtonCode();
        return handler.handle(new CallbackContent(1L, code, code, code, null));
    }

    @Test
    void bothButtonsKeepKeyboardWhileEditing() {
        var expected = List.of(BotResponse.post(1L, "Сначала завершите создание запроса."));
        assertEquals(expected, click(load, FsmStates.ASK_CITY));
        assertEquals(expected, click(more, FsmStates.ASK_CITY));
        verifyNoInteractions(ui);
    }

    @Test
    void onlyMoreContinuesFavourites() {
        assertEquals(List.of(BotResponse.post(1L, "Для просмотра новых вакансий закончите просмотр избранных вакансий.")),
                click(load, FsmStates.WATCH_FAVOURITE));
        verifyNoInteractions(ui);
        var favourite = BotResponse.post(1L, "Избранная вакансия");
        when(ui.outputFavouriteVacancies(1L)).thenReturn(List.of(favourite));
        assertEquals(List.of(BotResponse.post(1L, "Загрузка", null, true), favourite),
                click(more, FsmStates.WATCH_FAVOURITE));
        verify(ui, never()).outputVacancies(1L);
    }

    @Test
    void bothButtonsRespectStoppedSearch() {
        when(users.isSearching(1L)).thenReturn(false);
        var expected = List.of(BotResponse.post(1L, "Поиск остановлен. Для возобновления введите /continue."));
        assertEquals(expected, click(load, FsmStates.FREE));
        assertEquals(expected, click(more, FsmStates.FREE));
        verifyNoInteractions(ui);
    }

    @Test
    void bothButtonsShowVacanciesWhenSearching() {
        when(users.isSearching(1L)).thenReturn(true);
        var vacancy = BotResponse.post(1L, "Java");
        when(ui.outputVacancies(1L)).thenReturn(List.of(vacancy));
        var expected = List.of(BotResponse.post(1L, "Загрузка", null, true), vacancy);
        assertEquals(expected, click(load, FsmStates.FREE));
        assertEquals(expected, click(more, FsmStates.FREE));
    }
}
