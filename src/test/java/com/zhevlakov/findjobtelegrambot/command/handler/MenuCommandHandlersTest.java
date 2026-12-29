package com.zhevlakov.findjobtelegrambot.command.handler;

import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.request.ReplyKeyboardMarkup;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.FavouriteCommandHandler;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.QueryFormatter;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.repository.UserVacancyRepository;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MenuCommandHandlersTest {
    private static final long USER_ID = 1L;
    private final Message message = mock(Message.class);
    private final UserService users = mock(UserService.class);
    private final UserQueryService queries = mock(UserQueryService.class);
    private final UserVacancyRepository vacancies = mock(UserVacancyRepository.class);
    private final VacancyUiManager ui = mock(VacancyUiManager.class);
    private final FavouriteCommandHandler favourite = new FavouriteCommandHandler(
            ui, users, new UserVacancyService(vacancies, users), new KeyboardGenerator());
    private final CurrentQueryCommandHandler currentQuery =
            new CurrentQueryCommandHandler(users, queries, new QueryFormatter());

    @BeforeEach
    void setUp() {
        var chat = mock(Chat.class);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(USER_ID);
        when(users.haveUser(USER_ID)).thenReturn(true);
        when(users.getUserById(USER_ID)).thenReturn(new UserEntity(USER_ID, "test", FsmStates.FREE, null));
    }

    @Test
    void emptyFavouritesLeaveUserFree() {
        when(vacancies.updateToNotViewed(USER_ID, VacancyStatus.FAVOURITE)).thenReturn(0);

        assertEquals(List.of(BotResponse.post(USER_ID, "У вас нет избранных вакансий.")),
                favourite.handle(message));

        verify(users, never()).changeUserState(anyLong(), any());
        verifyNoInteractions(ui);
    }

    @Test
    void existingFavouritesStartBrowsing() {
        when(vacancies.updateToNotViewed(USER_ID, VacancyStatus.FAVOURITE)).thenReturn(1);
        var page = List.of(BotResponse.post(USER_ID, "Java Developer"));
        when(ui.outputFavouriteVacancies(USER_ID)).thenReturn(page);

        var responses = favourite.handle(message);
        assertInstanceOf(ReplyKeyboardMarkup.class, responses.getFirst().keyboard());
        assertEquals(page, responses.subList(1, responses.size()));

        verify(users).changeUserState(USER_ID, FsmStates.WATCH_FAVOURITE);
    }

    @Test
    void missingQueryProducesNoMessages() {
        when(queries.hasQuery(USER_ID)).thenReturn(false);

        assertTrue(currentQuery.handle(message).isEmpty());
        verify(queries, never()).getByChatId(USER_ID);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void missingPositionProducesNoticeEvenWithOtherFields(String position) {
        var query = new UserQuery();
        query.setPosition(position);
        query.setCity("Минск");
        when(queries.hasQuery(USER_ID)).thenReturn(true);
        when(queries.getByChatId(USER_ID)).thenReturn(query);

        assertEquals(List.of(BotResponse.post(USER_ID, "Запрос не задан.")), currentQuery.handle(message));
    }

    @Test
    void queryWithPositionIsDisplayed() {
        var query = new UserQuery();
        query.setPosition("Java");
        when(queries.hasQuery(USER_ID)).thenReturn(true);
        when(queries.getByChatId(USER_ID)).thenReturn(query);

        assertEquals(List.of(BotResponse.post(USER_ID, "<i>Должность:</i> Java.")), currentQuery.handle(message));
    }
}
