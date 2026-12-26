package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseDispatcher;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.manager.VacancyManager;
import com.zhevlakov.findjobtelegrambot.vacancy.manager.VacancyManagerAnswer;
import com.zhevlakov.findjobtelegrambot.vacancy.ui.VacancyUiManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.StringJoiner;

@Component
public class VacancyDeliveryManager {
    private final VacancyManager vacancyManager;
    private final UserService userService;
    private final BotResponseDispatcher responseDispatcher;
    private final VacancyUiManager vacancyUiManager;
    private final Logger log = LoggerFactory.getLogger(VacancyDeliveryManager.class);

    public VacancyDeliveryManager(
            VacancyManager vacancyManager,
            UserService userService,
            BotResponseDispatcher responseDispatcher,
            VacancyUiManager vacancyUiManager
    ) {
        this.vacancyManager = vacancyManager;
        this.userService = userService;
        this.responseDispatcher = responseDispatcher;
        this.vacancyUiManager = vacancyUiManager;
    }

    public void searchAndNotify(Long userId) {
        var answer = vacancyManager.fetch(userId);
        int newVacanciesAmount = answer.vacancyNumber();
        if (userService.isSearching(userId)) {
            if (answer.errorList() != null && !answer.errorList().isEmpty()) {
                log.warn("Произошла ошибка при сборе вакансий: {}", makeErrorMessage(answer));
            }

            if (newVacanciesAmount != 0) {
                var suggestion = vacancyUiManager.suggestToOutputVacancies(userId, newVacanciesAmount);
                responseDispatcher.sendResponses(suggestion);
            }
        }
    }

    public List<BotResponse> searchAndShow(Long userId) {
        var answer = vacancyManager.fetch(userId);
        int newVacanciesAmount = answer.vacancyNumber();

        // если найдено 0 и произошла ошибка, то вывести ошибку пользователю
        boolean hasErrors = answer.errorList() != null && !answer.errorList().isEmpty();

        if (hasErrors && newVacanciesAmount == 0) {
            log.error("Произошла ошибка при сборе вакансий: {}", makeErrorMessage(answer));
            return BotResponse.asList(
                    BotResponse.error(userId, "При сборке вакансий произошла ошибка. Попробуйте позже.")
            );
        }

        if (hasErrors) {
            log.error("Произошла ошибка при сборе вакансий: {}", makeErrorMessage(answer));
        }

        if (newVacanciesAmount == 0) {
            return BotResponse.asList(BotResponse.post(userId, "Вакансиий <b>не были</b> найдены."));
        }

        return vacancyUiManager.outputVacancies(userId);
    }

    private String makeErrorMessage(VacancyManagerAnswer answer) {
        StringJoiner responseText = new StringJoiner("\n");
        answer.errorList().forEach(responseText::add);
        return responseText.toString();
    }
}
