package com.zhevlakov.findjobtelegrambot.callback.handler.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.CallbackContent;
import com.zhevlakov.findjobtelegrambot.callback.CallbackHandler;
import com.zhevlakov.findjobtelegrambot.callback.code.InlineDataCode;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class LoadCallbackHandler implements CallbackHandler {
    private final UserService userService;
    private final VacancyUiManager vacancyUiManager;

    public LoadCallbackHandler(
            UserService userService,
            VacancyUiManager vacancyUiManager
    ) {
        this.userService = userService;
        this.vacancyUiManager = vacancyUiManager;
    }

    @Override
    public List<BotResponse> handle(CallbackContent callbackContent) {
        var userId = callbackContent.chatId();
        var state = userService.getUserById(userId).getState();
        if (state.isEditingQuery()) {
            return BotResponse.asList(BotResponse.post(userId, "Сначала завершите создание запроса."));
        }

        if (state == FsmStates.WATCH_FAVOURITE) {
            return BotResponse.asList(BotResponse.post(userId, "Для просмотра новых вакансий закончите просмотр избранных вакансий."));
        }

        if (!userService.isSearching(userId)) {
            return BotResponse.asList(BotResponse.post(userId, "Поиск остановлен. Для возобновления введите /continue."));
        }

        var responses = new ArrayList<>(vacancyUiManager.outputVacancies(userId));
        responses.addFirst(BotResponse.post(userId, "Загрузка", null, true));
        return responses;
    }

    @Override
    public InlineDataCode queryCode() {
        return InlineDataCode.VACANCY_LOAD;
    }
}
