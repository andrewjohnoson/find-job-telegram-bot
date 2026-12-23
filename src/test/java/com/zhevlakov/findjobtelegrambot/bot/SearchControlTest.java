package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.SendResponse;
import com.zhevlakov.findjobtelegrambot.command.handler.ContinueSearchingCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.StopSearchingCommandHandler;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SearchControlTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final UserService users = new UserService(repository);

    private Message message() {
        var message = mock(Message.class);
        var chat = mock(Chat.class);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(1L);
        return message;
    }

    @Test
    void shouldRejectMissingOrEmptyQueryAndUnfinishedDialog() {
        var user = new UserEntity(1L, "test", FsmStates.FREE, null);
        var handler = new ContinueSearchingCommandHandler(users);
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Сначала создайте поисковый запрос.", handler.handle(message()).getFirst().text());
        user.setUserQuery(new UserQuery());
        assertEquals("Сначала создайте поисковый запрос.", handler.handle(message()).getFirst().text());
        user.getUserQuery().setPosition("Java");
        user.setState(FsmStates.ASK_CITY);
        assertEquals("Сначала завершите создание запроса.", handler.handle(message()).getFirst().text());
        verify(repository, never()).updateSearching(anyLong(), anyBoolean());
    }

    @Test
    void shouldReportRepeatedCommands() {
        var user = new UserEntity(1L, "test", FsmStates.FREE, new UserQuery());
        user.getUserQuery().setPosition("Java");
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.updateSearching(1L, true)).thenReturn(1, 0);
        when(repository.updateSearching(1L, false)).thenReturn(1, 0);
        var resume = new ContinueSearchingCommandHandler(users);
        var stop = new StopSearchingCommandHandler(users);

        assertEquals("Поиск вакансий возобновлён.", resume.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий уже выполняется.", resume.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий остановлен.", stop.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий уже остановлен.", stop.handle(message()).getFirst().text());
    }

    @Test
    void shouldCheckFlagForEachVacancyAndMarkOnlySuccessfulDeliveries() {
        var bot = mock(TelegramBot.class);
        var vacancies = mock(UserVacancyService.class);
        var sender = new TelegramMessageSenderService(bot);
        var delivery = new VacancyDeliveryService(users, vacancies);
        var request = new SendMessage(1L, "Java");
        var response = mock(SendResponse.class);
        when(bot.execute(request)).thenReturn(response);
        when(response.isOk()).thenReturn(true, false);
        when(repository.isSearching(1L)).thenReturn(true, false, true);

        assertTrue(delivery.sendNewVacancy(1L, 10L, () -> sender.sendMessage(request)));
        assertFalse(delivery.sendNewVacancy(1L, 11L, () -> sender.sendMessage(request)));
        verify(bot).execute(request);
        assertFalse(delivery.sendNewVacancy(1L, 12L, () -> sender.sendMessage(request)));
        verify(bot, times(2)).execute(request);
        verify(vacancies).markAsViewed(10L);
        verifyNoMoreInteractions(vacancies);
    }
}
