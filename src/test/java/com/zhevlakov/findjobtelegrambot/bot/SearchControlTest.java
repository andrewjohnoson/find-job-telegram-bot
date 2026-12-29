package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.SendResponse;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.handler.ContinueSearchingCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.StopSearchingCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.SearchVacanciesCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.limiter.SearchRateLimiter;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryManager;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SearchControlTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final KeyboardGenerator keyboards = new KeyboardGenerator();
    private final UserService users = new UserService(repository);
    private final VacancyDeliveryManager delivery = mock(VacancyDeliveryManager.class);
    private final SearchRateLimiter limiter = mock(SearchRateLimiter.class);
    private final SearchVacanciesCommandHandler search = new SearchVacanciesCommandHandler(users, delivery, limiter, keyboards);

    private Message message() {
        var message = mock(Message.class);
        var chat = mock(Chat.class);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(1L);
        return message;
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void oneTimeSearchPreservesSubscription(boolean searching) {
        var user = new UserEntity(1L, "test", FsmStates.FREE, new UserQuery());
        user.getUserQuery().setPosition("Java");
        user.setSearching(searching);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(limiter.tryAcquire(1L)).thenReturn(Duration.ZERO);
        var page = List.of(BotResponse.newVacancy(1L, "Java", null, 10L));
        when(delivery.searchAndShow(1L)).thenReturn(page);

        assertEquals(page, search.handle(message()));

        verify(delivery).searchAndShow(1L);
        verify(repository, never()).updateSearching(anyLong(), anyBoolean());
        assertEquals(searching, user.getSearching());
    }

    @ParameterizedTest
    @CsvSource({"800, 1", "5000, 5", "5001, 6"})
    void blockedSearchRoundsWaitUpAndSkipsFetching(long millis, long seconds) {
        var user = new UserEntity(1L, "test", FsmStates.FREE, new UserQuery());
        user.getUserQuery().setPosition("Java");
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(limiter.tryAcquire(1L)).thenReturn(Duration.ofMillis(millis));

        var response = search.handle(message());

        assertEquals(List.of(BotResponse.post(1L,
                "Подождите %d секунд, чтобы отправить следующий запрос".formatted(seconds))), response);
        verifyNoInteractions(delivery);
        verify(repository, never()).updateSearching(anyLong(), anyBoolean());
    }

    @Test
    void oneTimeSearchRequiresACompletedQuery() {
        var user = new UserEntity(1L, "test", FsmStates.FREE, null);
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Сначала создайте поисковый запрос.", search.handle(message()).getFirst().text());
        user.setUserQuery(new UserQuery());
        user.getUserQuery().setPosition("Java");
        user.setState(FsmStates.ASK_CITY);
        assertEquals("Сначала завершите создание запроса.", search.handle(message()).getFirst().text());

        verifyNoInteractions(limiter, delivery);
        verify(repository, never()).updateSearching(anyLong(), anyBoolean());
    }

    @Test
    void shouldRejectMissingOrEmptyQueryAndUnfinishedDialog() {
        var user = new UserEntity(1L, "test", FsmStates.FREE, null);
        var handler = new ContinueSearchingCommandHandler(users, keyboards);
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
        var resume = new ContinueSearchingCommandHandler(users, keyboards);
        var stop = new StopSearchingCommandHandler(users, keyboards);

        assertEquals("Поиск вакансий возобновлён.", resume.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий уже выполняется.", resume.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий остановлен.", stop.handle(message()).getFirst().text());
        assertEquals("Поиск вакансий уже остановлен.", stop.handle(message()).getFirst().text());
    }

    @Test
    void shouldMarkOnlySuccessfullySentVacanciesAsViewed() {
        var bot = mock(TelegramBot.class);
        var vacancies = mock(UserVacancyService.class);
        var sender = new TelegramMessageSenderService(bot);
        var delivery = new VacancyDeliveryService(vacancies);
        var request = new SendMessage(1L, "Java");
        var response = mock(SendResponse.class);
        when(bot.execute(request)).thenReturn(response);
        when(response.isOk()).thenReturn(true, false);

        assertTrue(delivery.sendNewVacancy(10L, () -> sender.sendMessage(request)));
        assertFalse(delivery.sendNewVacancy(11L, () -> sender.sendMessage(request)));
        verify(bot, times(2)).execute(request);
        verify(vacancies).markAsViewed(10L);
        verifyNoMoreInteractions(vacancies);
    }
}
