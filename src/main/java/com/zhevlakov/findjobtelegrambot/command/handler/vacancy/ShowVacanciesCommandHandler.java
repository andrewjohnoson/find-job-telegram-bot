package com.zhevlakov.findjobtelegrambot.command.handler.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ShowVacanciesCommandHandler implements CommandHandler {
    private final UserService userService;
    private final VacancyUiManager vacancyUiManager;

    public ShowVacanciesCommandHandler(
            UserService userService,
            VacancyUiManager vacancyUiManager
    ) {
        this.userService = userService;
        this.vacancyUiManager = vacancyUiManager;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        return show(message.chat().id());
    }

    public List<BotResponse> show(Long userId) {
        var state = userService.getUserById(userId).getState();
        if (state.isEditingQuery()) {
            return BotResponse.asList(BotResponse.post(userId, "Сначала завершите создание запроса."));
        }

        if (state == FsmStates.WATCH_FAVOURITE) {
            return BotResponse.asList(BotResponse.post(userId, "Для просмотра новых вакансий закончите просмотр избранных вакансий."));
        }

        return vacancyUiManager.outputVacancies(userId);
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.VACANCIES;
    }
}
