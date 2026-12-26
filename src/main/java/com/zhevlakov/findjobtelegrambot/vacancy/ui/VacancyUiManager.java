package com.zhevlakov.findjobtelegrambot.vacancy.ui;

import com.pengrad.telegrambot.model.request.Keyboard;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.code.InlineDataCode;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardButtonContent;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VacancyUiManager {
    private final VacancyResponseFactory responseFactory;
    private final UserVacancyService userVacancyService;
    private final VacancyKeyboardTemplates vacancyKeyboardTemplates;
    private final Logger log = LoggerFactory.getLogger(VacancyUiManager.class);

    public VacancyUiManager(
            VacancyResponseFactory responseFactory,
            UserVacancyService userVacancyService,
            VacancyKeyboardTemplates vacancyKeyboardTemplates
    ) {
        this.responseFactory = responseFactory;
        this.userVacancyService = userVacancyService;
        this.vacancyKeyboardTemplates = vacancyKeyboardTemplates;
    }

    @Transactional
    public List<BotResponse> outputVacancies(Long userId) {
        List<UserVacancy> userVacancyList = userVacancyService.findUnviewedVacancies(userId);

        // Проверка: есть есть ли в списке вакансии
        if (userVacancyList == null || userVacancyList.isEmpty()) {
            log.info("Все вакансии уже показаны для пользователя id={}.", userId);
            return BotResponse.asList(BotResponse.post(userId, "Все вакансии уже показаны."));
        }

        log.info("Для пользователя userId={} выводится {} вакансий.", userId, userVacancyList.size());
        log.debug("Выводимые вакансии: {}", userVacancyList);

        // Добавляются кнопки "В избранное" и "Скрыть"
        return responseFactory.buildResponse(userId, userVacancyList,
                vacancy -> {
                    var vacancyId = vacancy.getVacancy().getId();
                    return List.of(
                            KeyboardButtonContent.standardButton(
                                    InlineDataCode.VACANCY_FAVOURITE.buttonText(),
                                    InlineDataCode.VACANCY_FAVOURITE.inlineButtonCode() + "-" + vacancyId),
                            KeyboardButtonContent.standardButton(
                                    InlineDataCode.VACANCY_HIDE.buttonText(),
                                    InlineDataCode.VACANCY_HIDE.inlineButtonCode() + "-" + vacancyId)
                    );
                });
    }

    @Transactional
    public List<BotResponse> outputFavouriteVacancies(Long userId) {
        List<UserVacancy> vacancies = userVacancyService.getFavouriteUserVacancies(userId);
        log.info("Выводимые избранные вакансии: {}", vacancies);

        // Проверка: есть ли избранные вакансии
        if (vacancies == null || vacancies.isEmpty()) {
            log.info("Нет избранных вакансий у пользователя id={}", userId);

            Keyboard keyboard = vacancyKeyboardTemplates.continueVacancySearchingKeyboard();
            return BotResponse.asList(BotResponse.post(userId, "У вас нет избранных вакансий.", keyboard));
        }

        // Генерируются вакансии с кнопкой "Убрать из избранных"
        return responseFactory.buildResponse(
                userId,
                vacancies,
                vacancy -> {
                    var vacancyId = vacancy.getVacancy().getId();
                    return List.of(
                            KeyboardButtonContent.standardButton(
                                    InlineDataCode.VACANCY_NOT_FAVOURITE.buttonText(),
                                    InlineDataCode.VACANCY_NOT_FAVOURITE.inlineButtonCode() + "-" + vacancyId)
                    );
                }
        );
    }

    public List<BotResponse> suggestToOutputVacancies(Long userId, Integer amount) {
        StringBuilder message = new StringBuilder("Было найдено вакансий – <b>%s</b>.");
        Keyboard showKeyboard = null;
        if (amount > 0) {
            message.append("\n\nПоказать?");
            showKeyboard = vacancyKeyboardTemplates.loadKeyboard();
        }

        String outputMessage = message.toString().formatted(amount);
        return List.of(BotResponse.post(userId, outputMessage, showKeyboard));
    }
}
