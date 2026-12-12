package com.zhevlakov.findjobtelegrambot.fsm;

import com.zhevlakov.findjobtelegrambot.bot.BotResponse;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskEmploymentTypeFsmStep;
import com.zhevlakov.findjobtelegrambot.fsm.steps.AskSalaryFsmStep;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.QueryFormatter;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QueryFsmWizardServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private AskSalaryFsmStep salaryStep;

    @Mock
    private AskEmploymentTypeFsmStep askEmploymentTypeStep;

    @Mock
    private UserQueryService queryService;

    @Mock
    private KeyboardGenerator keyboardGenerator;

    @Mock
    private QueryFormatter queryFormatter;

    private QueryFsmWizardService wizardService;

    @BeforeEach
    void setUp() {
        when(salaryStep.currentState()).thenCallRealMethod();
        when(salaryStep.inputType()).thenCallRealMethod();
        when(salaryStep.nextState()).thenCallRealMethod();
        when(salaryStep.validator()).thenReturn(s -> s.matches("^[0-9]+(-[0-9]+)?$"));

        when(askEmploymentTypeStep.currentState()).thenCallRealMethod();
        when(askEmploymentTypeStep.responseMessage()).thenCallRealMethod();
        when(askEmploymentTypeStep.inputType()).thenCallRealMethod();

        wizardService = new QueryFsmWizardService(
                userService,
                List.of(salaryStep, askEmploymentTypeStep),
                queryService,
                keyboardGenerator,
                queryFormatter
        );
    }

    // Проверяет, что FSM валидирует данные
    @Test
    void shouldStayOnSalaryStep() {
        Long userId = 1L;
        Long userQueryId = 2L;
        UserQuery userQuery = new UserQuery(userQueryId, null, null, null, null);
        UserEntity user = new UserEntity(userId, null, FsmStates.ASK_SALARY, userQuery);
        UserEntity userNextState = new UserEntity(userId, null, FsmStates.ASK_WORK_FORMAT, userQuery);
        when(userService.getUserById(userId)).thenReturn(user);

        when(userService.changeUserState(user, salaryStep.nextState())).thenReturn(null);

        try (var botResponseMock = mockStatic(BotResponse.class, CALLS_REAL_METHODS)) {
            wizardService.processUsualInput(userId, "1200.50");
            botResponseMock.verify(() ->
                    BotResponse.error(userId, "Введены невалидные данные."));
        }

        when(queryService.getByChatId(userId)).thenReturn(userQuery);
        doNothing().when(salaryStep).setProperty(userQuery, "1200-1400");
        when(queryService.updateQuery(userQuery)).thenReturn(null);
        when(userService.changeUserState(user, salaryStep.nextState())).then(invocation -> {
            UserEntity testingUser = invocation.getArgument(0);
            FsmStates nextState = invocation.getArgument(1);
            testingUser.setState(nextState);
            return null;
        });

        when(keyboardGenerator.buildInlineKeyboard(askEmploymentTypeStep, userNextState.getUserId())).thenReturn(null);

        try (var botResponseMock = mockStatic(BotResponse.class, CALLS_REAL_METHODS)) {
            wizardService.processUsualInput(userId, "1200-1400");
            botResponseMock.verify(() ->
                    BotResponse.post(userNextState.getUserId(), askEmploymentTypeStep.responseMessage(), null,
                            true, false)
                    );
        }
    }


}