package com.zhevlakov.findjobtelegrambot.fsm;

import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.QueryFormatter;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QueryFsmWizardService {
    private final Logger log = LoggerFactory.getLogger(QueryFsmWizardService.class);

    private final Map<FsmStates, FsmStep> steps;
    private final UserService userService;
    private final UserQueryService queryService;
    private final KeyboardGenerator keyboardGenerator;
    private final QueryFormatter queryFormatter;

    public QueryFsmWizardService(
            UserService userService,
            List<FsmStep> fsmStepList,
            UserQueryService queryService,
            KeyboardGenerator keyboardGenerator,
            QueryFormatter queryFormatter
    ) {
        this.steps = fsmStepList.stream()
                .collect(Collectors.toMap(
                        FsmStep::currentState,
                        Function.identity(),
                        (existing, _) -> existing,
                        HashMap::new
                ));
        this.userService = userService;
        this.queryService = queryService;
        this.keyboardGenerator = keyboardGenerator;
        this.queryFormatter = queryFormatter;
    }

    @Transactional
    public List<BotResponse> start(Long chatId) {
        var user = userService.getUserById(chatId);
        user.setSearching(false);
        user.setState(FsmStates.ASK_POSITION);

        if (user.getUserQuery() == null) {
            user.setUserQuery(new UserQuery());
        }

        userService.updateUser(user);
        var intro = BotResponse.post(chatId, "После заполнения запроса уведомления включатся автоматически.",
                keyboardGenerator.getReplyKeyboard(user));
        return List.of(intro, buildPost(user, null));
    }

    private BotResponse confirm(UserEntity user) {
        var chatId = user.getUserId();
        var keyboard = keyboardGenerator.getReplyKeyboard(user);
        var message = queryFormatter.outputUserQuery(queryService.getByChatId(chatId));
        return BotResponse.post(chatId, message, keyboard, true);
    }

    @Transactional
    public BotResponse cancel(Long chatId) {
        var user = userService.getUserById(chatId);
        user.setState(FsmStates.FREE);
        userService.updateUser(user);
        var keyboard = keyboardGenerator.getReplyKeyboard(user);

        return BotResponse.post(chatId, "Создание запроса отменено.", keyboard);
    }

    private FsmStep getCurrentStep(UserEntity user) {
        var userState = user.getState();
        FsmStep currentStep = steps.get(userState);
        if (currentStep == null) {
            log.error("Нет шага с таким состоянием = {}", userState.toString());
            throw new IllegalStateException("Произошла ошибка.");
        }

        return currentStep;
    }

    @Transactional
    public BotResponse processUsualInput(Long chatId, String input) {
        var user = userService.getUserById(chatId);

        var step = getCurrentStep(user);

        if (step.inputType().equals(InputType.INLINE_CHOICE)) {
            log.error("Пользователь вводит текст, когда нужно выбирать вариант ответа.");
            return BotResponse.error(chatId, "Необходимо выбрать вариант ответа.");
        }

        return applyInput(user, step, input);
    }

    @Transactional
    public BotResponse processChoice(Long chatId, String input) {
        var user = userService.getUserById(chatId);
        var step = getCurrentStep(user);

        return applyChoiceInput(user, step, input);
    }

    private BotResponse applyInput(UserEntity user, FsmStep step, String input) {
        var chatId = user.getUserId();

        if (input == null) {
            advance(user, step);
            return buildPost(user, step);
        }

        if (step.validator() != null && !step.validator().test(input)) {
            log.error("Введены невалидные данные={} при обработке в состоянии={}", input, user.getState());
            return BotResponse.error(chatId, "Введены невалидные данные.");
        }

        var query = queryService.getByChatId(chatId);

        step.setProperty(query, input);
        queryService.updateQuery(query);

        advance(user, step);

        return buildPost(user, step);
    }

    private BotResponse applyChoiceInput(UserEntity user, FsmStep step, String input) {
        var chatId = user.getUserId();

        if (input == null) {
            advance(user, step);
            return buildPost(user, step);
        }

        var query = queryService.getByChatId(chatId);

        step.setProperty(query, input);
        queryService.updateQuery(query);

        return buildPost(user, step);
    }

    private void advance(UserEntity user, FsmStep step) {
        var next = step.nextState();
        if (next == FsmStates.FREE) {
            user.setSearching(user.getUserQuery().hasPosition());
        }
        userService.changeUserState(user, next);
    }

    private BotResponse buildPost(UserEntity user, FsmStep prevStep) {
        if (user.getState().equals(FsmStates.FREE)) {
            return confirm(user);
        }

        var step = getCurrentStep(user);

        var keyboard = switch (step.inputType()) {
            case USUAL_TEXT -> keyboardGenerator.getKeepPrevStateKeyboard(user.getState().name());
            case REPLY_CHOICE -> null;
            case INLINE_CHOICE, INLINE_BUTTON -> keyboardGenerator.buildInlineKeyboard(step, user.getUserId());
        };

        Boolean updateKeyboard = prevStep != null
                && step.inputType().equals(prevStep.inputType())
                && step.currentState().equals(prevStep.currentState());

        return BotResponse.post(user.getUserId(), step.responseMessage(), keyboard, true, updateKeyboard);
    }
}
