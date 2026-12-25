package com.zhevlakov.findjobtelegrambot.command.handler.vacancy;

import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.request.Keyboard;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyKeyboardTemplates;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FavouriteCommandHandler implements CommandHandler {
    private final VacancyUiManager vacancyUiManager;
    private final UserService userService;
    private final UserVacancyService userVacancyService;
    private final VacancyKeyboardTemplates vacancyKeyboardTemplates;

    public FavouriteCommandHandler(
            VacancyUiManager vacancyUiManager,
            UserService userService,
            UserVacancyService userVacancyService,
            VacancyKeyboardTemplates vacancyKeyboardTemplates
    ) {
        this.vacancyUiManager = vacancyUiManager;
        this.userService = userService;
        this.userVacancyService = userVacancyService;
        this.vacancyKeyboardTemplates = vacancyKeyboardTemplates;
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
            Keyboard keyboard =
                    vacancyKeyboardTemplates.continueVacancySearchingKeyboard();
            return BotResponse.asList(
                    BotResponse.post(
                            userId,
                            "Вы уже просматриваете изрбанные вакансии.",
                            keyboard
                    )
            );
        }

        userService.changeUserState(userId, FsmStates.WATCH_FAVOURITE);
        userVacancyService.makeVisible(userId, VacancyStatus.FAVOURITE);

        return vacancyUiManager.outputFavouriteVacancies(userId);
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.FAVOURITE;
    }
}
