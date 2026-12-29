package com.zhevlakov.findjobtelegrambot.command.handler.vacancy;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class FavouriteCommandHandler implements CommandHandler {
    private final VacancyUiManager vacancyUiManager;
    private final UserService userService;
    private final UserVacancyService userVacancyService;
    private final KeyboardGenerator keyboardGenerator;

    public FavouriteCommandHandler(
            VacancyUiManager vacancyUiManager,
            UserService userService,
            UserVacancyService userVacancyService,
            KeyboardGenerator keyboardGenerator
    ) {
        this.vacancyUiManager = vacancyUiManager;
        this.userService = userService;
        this.userVacancyService = userVacancyService;
        this.keyboardGenerator = keyboardGenerator;
    }

    @Override
    @Transactional
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();
        var state = userService.getUserById(userId).getState();
        if (state.isEditingQuery()) {
            return BotResponse.asList(BotResponse.post(userId, "Сначала завершите создание запроса."));
        }
        if (state == FsmStates.WATCH_FAVOURITE) {
            return List.of(BotResponse.post(userId, "Вы уже просматриваете избранные вакансии.",
                    keyboardGenerator.getFavouriteKeyboard()));
        }

        int favouriteCount = userVacancyService.makeVisible(userId, VacancyStatus.FAVOURITE);
        if (favouriteCount == 0) {
            return BotResponse.asList(BotResponse.post(userId, "У вас нет избранных вакансий."));
        }

        userService.changeUserState(userId, FsmStates.WATCH_FAVOURITE);
        var responses = new ArrayList<BotResponse>();
        responses.add(BotResponse.post(userId, "Избранные вакансии", keyboardGenerator.getFavouriteKeyboard()));
        responses.addAll(vacancyUiManager.outputFavouriteVacancies(userId));
        return responses;
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.FAVOURITE;
    }
}
