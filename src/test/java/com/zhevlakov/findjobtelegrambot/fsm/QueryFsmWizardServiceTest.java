package com.zhevlakov.findjobtelegrambot.fsm;

import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.zhevlakov.findjobtelegrambot.bot.UpdateHandler;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseCallbackDispatcher;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseDispatcher;
import com.zhevlakov.findjobtelegrambot.callback.CallbackDispatcher;
import com.zhevlakov.findjobtelegrambot.command.CommandDispatcher;
import com.zhevlakov.findjobtelegrambot.command.handler.CancelCommandHandler;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskEmploymentTypeFsmStep;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskSalaryFsmStep;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskPositionFsmStep;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserRepository;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.QueryFormatter;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryFsmWizardServiceTest {

    private static final Long CHAT_ID = 1L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserQueryService queryService;

    @Mock
    private KeyboardGenerator keyboardGenerator;

    @Mock
    private QueryFormatter queryFormatter;

    private UserService userService;
    private QueryFsmWizardService wizardService;
    private AskEmploymentTypeFsmStep employmentStep;
    private UserEntity user;
    private UserQuery query;

    @BeforeEach
    void setUp() {
        query = new UserQuery();
        query.setSalary("1000");
        user = new UserEntity(CHAT_ID, null, FsmStates.ASK_SALARY, query);
        when(userRepository.findById(CHAT_ID)).thenReturn(Optional.of(user));

        userService = new UserService(userRepository);
        var salaryStep = new AskSalaryFsmStep(new UserQueryValidator(queryService));
        employmentStep = new AskEmploymentTypeFsmStep(queryService);
        wizardService = new QueryFsmWizardService(
                userService, List.of(new AskPositionFsmStep(new UserQueryValidator(queryService)), salaryStep, employmentStep), queryService,
                keyboardGenerator, queryFormatter
        );
    }

    @Test
    void shouldPauseSearchWhileEditingAndKeepItStoppedAfterCancel() {
        user.setState(FsmStates.FREE);
        user.setSearching(true);
        query.setPosition("Java");
        wizardService.start(CHAT_ID);
        assertEquals(false, user.getSearching());
        wizardService.cancel(CHAT_ID);
        assertEquals(false, user.getSearching());
    }

    @Test
    void shouldStartSearchOnLastStep() {
        user.setState(FsmStates.ASK_EMPLOYMENT_TYPE);
        query.setPosition("Java");
        when(queryService.getByChatId(CHAT_ID)).thenReturn(query);

        wizardService.processChoice(CHAT_ID, null);

        assertEquals(FsmStates.FREE, user.getState());
        assertEquals(true, user.getSearching());
    }

    @Test
    void shouldStayOnSalaryStepAfterInvalidInputAndAdvanceAfterCorrection() {
        var invalidResponse = wizardService.processUsualInput(CHAT_ID, "1200.50");

        assertEquals(BotResponse.error(CHAT_ID, "Введены невалидные данные."), invalidResponse);
        assertEquals(FsmStates.ASK_SALARY, user.getState());
        assertEquals("1000", query.getSalary());
        verifyNoInteractions(queryService);

        when(queryService.getByChatId(CHAT_ID)).thenReturn(query);
        var nextKeyboard = new InlineKeyboardMarkup();
        when(keyboardGenerator.buildInlineKeyboard(employmentStep, CHAT_ID)).thenReturn(nextKeyboard);

        var validResponse = wizardService.processUsualInput(CHAT_ID, "1200-1400");

        assertEquals(FsmStates.ASK_EMPLOYMENT_TYPE, user.getState());
        assertEquals("1200-1400", query.getSalary());
        verify(queryService).updateQuery(query);
        assertEquals(BotResponse.post(CHAT_ID, "Выберите тип занятости", nextKeyboard, true, false),
                validResponse);
    }

    @Test
    void shouldTreatNextMessageAsOrdinaryTextAfterCancel() {
        when(userRepository.existsById(CHAT_ID)).thenReturn(true);
        when(userRepository.existsByUserIdAndState(CHAT_ID, FsmStates.FREE))
                .thenAnswer(_ -> user.getState() == FsmStates.FREE);
        var cancelHandler = new CancelCommandHandler(userService, keyboardGenerator, wizardService);
        var commandDispatcher = new CommandDispatcher(List.of(cancelHandler), userService);
        var responses = mock(BotResponseDispatcher.class);
        var callbackResponses = mock(BotResponseCallbackDispatcher.class);
        var updateHandler = new UpdateHandler(
                mock(CallbackDispatcher.class), commandDispatcher, userService, new FsmDispatcher(wizardService),
                mock(ExecutorService.class), responses, callbackResponses
        );

        updateHandler.executeUpdate(messageUpdate("/cancel"), CHAT_ID);

        verify(responses).sendResponses(List.of(BotResponse.post(CHAT_ID, "Создание запроса отменено.")));
        assertEquals(FsmStates.FREE, user.getState());
        verify(userRepository).save(user);

        updateHandler.executeUpdate(messageUpdate("1200-1400"), CHAT_ID);

        verify(responses).sendResponses(List.of(BotResponse.post(CHAT_ID, "Рядовое сообщение.")));
        verifyNoInteractions(callbackResponses);
        assertEquals(FsmStates.FREE, user.getState());
        assertEquals("1000", query.getSalary());
        verifyNoInteractions(queryService);
    }

    private Update messageUpdate(String text) {
        var chat = mock(Chat.class);
        when(chat.id()).thenReturn(CHAT_ID);
        var message = mock(Message.class);
        when(message.chat()).thenReturn(chat);
        when(message.text()).thenReturn(text);
        var update = mock(Update.class);
        when(update.message()).thenReturn(message);
        return update;
    }
}
