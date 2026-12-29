package com.zhevlakov.findjobtelegrambot.command;

import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.request.ReplyKeyboardMarkup;
import com.pengrad.telegrambot.utility.BotUtils;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.handler.*;
import com.zhevlakov.findjobtelegrambot.command.handler.utility.MenuCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.utility.StartCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.FavouriteCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.SearchVacanciesCommandHandler;
import com.zhevlakov.findjobtelegrambot.command.limiter.SearchRateLimiter;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.fsm.QueryFsmWizardService;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskEmploymentTypeFsmStep;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskPositionFsmStep;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.*;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryManager;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReplyKeyboardTest {
    private final UserEntity user = new UserEntity(1L, "test", FsmStates.FREE, null);
    private final UserRepository repository = mock(UserRepository.class);
    private final UserService users = new UserService(repository);
    private final UserQueryService queries = mock(UserQueryService.class);
    private final UserVacancyService vacancies = mock(UserVacancyService.class);
    private final VacancyDeliveryManager delivery = mock(VacancyDeliveryManager.class);
    private final SearchRateLimiter limiter = mock(SearchRateLimiter.class);
    private final KeyboardGenerator keyboards = new KeyboardGenerator();
    private final QueryFormatter formatter = new QueryFormatter();
    private final QueryFsmWizardService wizard = new QueryFsmWizardService(users,
            List.of(new AskPositionFsmStep(new UserQueryValidator(queries)), new AskEmploymentTypeFsmStep(queries)),
            queries, keyboards, formatter);
    private final CommandDispatcher commands = new CommandDispatcher(List.of(
            new StartCommandHandler(users, keyboards),
            new MenuCommandHandler(keyboards, users),
            new NewQueryCommandHandler(users, wizard),
            new CancelCommandHandler(users, keyboards, wizard),
            new CurrentQueryCommandHandler(users, queries, formatter),
            new FavouriteCommandHandler(mock(VacancyUiManager.class), users, vacancies, keyboards),
            new ContinueSearchingCommandHandler(users, keyboards),
            new StopSearchingCommandHandler(users, keyboards),
            new SearchVacanciesCommandHandler(users, delivery, limiter, keyboards)
    ), users);

    @BeforeEach
    void setUp() {
        when(repository.existsById(1L)).thenReturn(true);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.existsByUserIdAndState(eq(1L), any())).thenAnswer(i -> user.getState() == i.getArgument(1));
        when(repository.updateState(eq(1L), any())).thenAnswer(i -> {
            user.setState(i.getArgument(1));
            return 1;
        });
        when(repository.updateSearching(eq(1L), anyBoolean())).thenAnswer(i -> {
            user.setSearching(i.getArgument(1));
            return 1;
        });
        when(queries.getByChatId(1L)).thenAnswer(i -> user.getUserQuery());
        when(queries.hasQuery(1L)).thenAnswer(i -> user.getUserQuery() != null);
    }

    private List<BotResponse> press(String text) {
        var message = BotUtils.parseUpdate("""
                {"message":{"chat":{"id":1},"from":{"id":1,"username":"test"},"text":"%s"}}
                """.formatted(text)).message();
        assertTrue(commands.isCommand(message), text);
        return commands.processCommand(message);
    }

    private void assertKeyboard(BotResponse response, String[]... rows) {
        var expected = new ReplyKeyboardMarkup(rows).resizeKeyboard(true);
        assertEquals(BotUtils.toJson(expected), BotUtils.toJson(response.keyboard()));
    }

    private void assertMenu(BotResponse response, boolean searching) {
        assertKeyboard(response, new String[]{"Искать сейчас", "📋 Мой запрос"},
                new String[]{"✏️ Изменить запрос", "⭐ Избранное"},
                new String[]{searching ? "🔕 Отключить уведомления" : "🔔 Включить уведомления"});
    }

    private void addQuery() {
        user.setUserQuery(new UserQuery());
        user.getUserQuery().setPosition("Java");
        user.setSearching(true);
    }

    @Test
    void newQueryAndEarlyCancelRestoreInitialMenu() {
        var initial = new String[]{"Новый запрос", "Избранное"};
        assertKeyboard(press("/start").getFirst(), initial);
        var responses = press("Новый запрос");
        assertKeyboard(responses.getFirst(), new String[]{"Отменить"});
        assertInstanceOf(InlineKeyboardMarkup.class, responses.getLast().keyboard());
        assertKeyboard(press("/menu").getFirst(), new String[]{"Отменить"});
        assertEquals(FsmStates.ASK_POSITION, user.getState());
        assertKeyboard(press("Отменить").getFirst(), initial);
        assertEquals(FsmStates.FREE, user.getState());
    }

    @Test
    void editingPausesNotificationsAndCompletionEnablesThem() {
        addQuery();
        assertMenu(press("/start").getFirst(), true);
        assertKeyboard(press("✏️ Изменить запрос").getFirst(), new String[]{"Отменить"});
        assertMenu(press("/cancel").getFirst(), false);
        press("✏️ Изменить запрос");
        user.setState(FsmStates.ASK_EMPLOYMENT_TYPE);
        assertMenu(wizard.processChoice(1L, null), true);
    }

    @Test
    void notificationButtonsAndCommandsRefreshMenuImmediately() {
        addQuery();
        assertMenu(press("🔕 Отключить уведомления").getFirst(), false);
        assertMenu(press("🔔 Включить уведомления").getFirst(), true);
        assertMenu(press("/stop").getFirst(), false);
        assertMenu(press("/continue").getFirst(), true);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void favouritesReturnToTheCorrectMenu(boolean hasQuery) {
        if (hasQuery) {
            addQuery();
        }
        when(vacancies.makeVisible(1L, VacancyStatus.FAVOURITE)).thenReturn(1);
        var page = press(hasQuery ? "⭐ Избранное" : "Избранное");
        assertKeyboard(page.getFirst(), new String[]{"⬅️ Главное меню"});
        assertEquals(FsmStates.WATCH_FAVOURITE, user.getState());
        var menu = press("⬅️ Главное меню").getFirst();
        assertEquals(FsmStates.FREE, user.getState());
        if (hasQuery) {
            assertMenu(menu, true);
        } else {
            assertKeyboard(menu, new String[]{"Новый запрос", "Избранное"});
        }
        verifyNoInteractions(delivery);
    }

    @Test
    void manualSearchFromFavouritesRestoresMenuEvenWhenRateLimited() {
        addQuery();
        user.setState(FsmStates.WATCH_FAVOURITE);
        when(limiter.tryAcquire(1L)).thenReturn(Duration.ofSeconds(2));

        var responses = press("Искать сейчас");

        assertMenu(responses.getFirst(), true);
        assertEquals(FsmStates.FREE, user.getState());
        verifyNoInteractions(delivery);
    }

    @Test
    void queryAndManualSearchButtonsUseExistingHandlers() {
        addQuery();
        assertTrue(press("📋 Мой запрос").getFirst().text().contains("Java"));
        when(limiter.tryAcquire(1L)).thenReturn(Duration.ZERO);
        press("Искать сейчас");
        verify(delivery).searchAndShow(1L);
        verify(repository, never()).updateSearching(anyLong(), anyBoolean());
    }
}
