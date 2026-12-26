package com.zhevlakov.findjobtelegrambot.command.handler.vacancy;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryManager;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SearchVacanciesCommandHandler implements CommandHandler {
    private final UserService userService;
    private final VacancyDeliveryManager vacancyDeliveryManager;


    public SearchVacanciesCommandHandler(
            UserService userService,
            VacancyDeliveryManager vacancyDeliveryManager
    ) {
        this.userService = userService;
        this.vacancyDeliveryManager = vacancyDeliveryManager;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();

        if (userService.hasState(userId, FsmStates.WATCH_FAVOURITE)) {
            userService.changeUserState(userId, FsmStates.FREE);
        }

        var text = switch (userService.getSearchStatus(userId)) {
            case NO_QUERY -> "Сначала создайте поисковый запрос.";
            case EDITING_QUERY -> "Сначала завершите создание запроса.";
            default -> null;
        };

        if (text != null) {
            return BotResponse.asList(BotResponse.post(userId, text));
        }

        return vacancyDeliveryManager.searchAndShow(userId);
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.SEARCH_VACANCIES;
    }
}
