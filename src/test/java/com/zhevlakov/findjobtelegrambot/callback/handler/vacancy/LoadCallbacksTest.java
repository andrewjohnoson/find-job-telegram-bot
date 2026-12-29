package com.zhevlakov.findjobtelegrambot.callback.handler.vacancy;

import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.request.ReplyKeyboardMarkup;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.CallbackContent;
import com.zhevlakov.findjobtelegrambot.callback.CallbackHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.ShowVacanciesCommandHandler;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.*;

class LoadCallbacksTest {
    private final UserService users = mock(UserService.class);
    private final VacancyUiManager ui = mock(VacancyUiManager.class);
    private final ShowVacanciesCommandHandler show = new ShowVacanciesCommandHandler(users, ui);
    private final LoadCallbackHandler load = new LoadCallbackHandler(show);
    private final LoadMoreCallbackHandler more = new LoadMoreCallbackHandler(ui, users);

    private List<BotResponse> click(CallbackHandler handler, FsmStates state) {
        when(users.getUserById(1L)).thenReturn(new UserEntity(1L, null, state, null));
        return click(handler);
    }

    private List<BotResponse> click(CallbackHandler handler) {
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

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void manualViewingDoesNotDependOnPeriodicSearch(boolean searching) {
        var user = new UserEntity(1L, null, FsmStates.FREE, null);
        user.setSearching(searching);
        when(users.getUserById(1L)).thenReturn(user);
        var message = mock(Message.class);
        var chat = mock(Chat.class);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(1L);
        var vacancy = BotResponse.newVacancy(1L, "Java", null, 10L);
        when(ui.outputVacancies(1L)).thenReturn(List.of(vacancy));

        assertEquals(List.of(vacancy), show.handle(message));
        assertEquals(List.of(vacancy), click(load));
        assertEquals(List.of(BotResponse.post(1L, "Загрузка", null, true), vacancy), click(more));
        verify(users, never()).isSearching(1L);
        assertEquals(searching, user.getSearching());
    }

    @Test
    void leavingFavouritesShowsSavedVacanciesWithSearchStopped() {
        var back = new ContinueVacancySearchingCallbackHandler(users, ui, new KeyboardGenerator());
        var vacancy = BotResponse.newVacancy(1L, "Java", null, 10L);
        when(ui.outputVacancies(1L)).thenReturn(List.of(vacancy));
        var responses = click(back, FsmStates.WATCH_FAVOURITE);
        assertInstanceOf(ReplyKeyboardMarkup.class, responses.getFirst().keyboard());
        assertEquals(true, responses.getFirst().removeKeyboard());
        assertEquals(List.of(vacancy), responses.subList(1, responses.size()));
        verify(users).changeUserState(1L, FsmStates.FREE);
    }
}
