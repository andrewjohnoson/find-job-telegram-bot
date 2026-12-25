package com.zhevlakov.findjobtelegrambot.vacancy.ui;

import com.pengrad.telegrambot.model.request.Keyboard;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.code.InlineDataCode;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardButtonContent;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyFormatter;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class VacancyResponseFactory {
    private final KeyboardGenerator keyboardGenerator;
    private final VacancyFormatter formatter;

    public VacancyResponseFactory(
            KeyboardGenerator keyboardGenerator,
            VacancyFormatter formatter
    ) {
        this.keyboardGenerator = keyboardGenerator;
        this.formatter = formatter;
    }

    /**
     *
     * Функция возвращает ответ тг-бота с вакансиями.
     * <br>
     * Здесь возвращаются объект BotResponse, где описана вакансия и
     * прикреплена клавиатура с кнопкой "Перейти" (переход по ссылке на вакансию).
     * Также можно добавить дополнительные кнопки с помощью {@code actionButtinsProvider}.
     *
     * @param userId Идентификатор пользователя
     * @param vacancies Список вакансий пользователя
     * @param actionButtonsProvider Лямбда-функция, которая позволяет
     *                              добавить дополнительные кнопки, если необходимо.
     * @return BotResponse
     */

    public List<BotResponse> buildResponse(
            Long userId,
            List<UserVacancy> vacancies,
            Function<UserVacancy, List<KeyboardButtonContent>> actionButtonsProvider
    ) {
        List<BotResponse> responses = vacancies.stream()
                .map(vacancy -> {
                    var vacancyId = vacancy.getVacancy().getId();
                    var url = vacancy.getVacancy().getUrl();

                    KeyboardButtonContent urlButton =  KeyboardButtonContent.urlButton(
                            InlineDataCode.VACANCY_CLICK.buttonText(),
                            InlineDataCode.VACANCY_CLICK.inlineButtonCode() + "-" + vacancyId,
                            url);

                    List<KeyboardButtonContent> buttons = new ArrayList<>();
                    buttons.add(urlButton);

                    if (actionButtonsProvider != null) {
                        buttons.addAll(actionButtonsProvider.apply(vacancy));
                    }

                    Keyboard keyboard = keyboardGenerator.buildInlineKeyboard(buttons);

                    var text = formatter.outputUserVacancy(vacancy);
                    if (vacancy.getStatus() == VacancyStatus.FREE) {
                        return BotResponse.newVacancy(userId, text, keyboard, vacancy.getId());
                    }
                    return BotResponse.post(userId, text, keyboard);
                })
                .collect(Collectors.toCollection(ArrayList::new));

        Keyboard showMoreKeyboard = generateLoadMoreKeyboard();

        responses.add(BotResponse.post(userId, "Нажмите, чтобы показать дальше.", showMoreKeyboard));
        return responses;
    }

    private Keyboard generateLoadMoreKeyboard() {
        KeyboardButtonContent showMoreButton = KeyboardButtonContent.standardButton(
                InlineDataCode.VACANCY_LOAD_MORE.buttonText(),
                InlineDataCode.VACANCY_LOAD_MORE.inlineButtonCode());

        return keyboardGenerator.buildInlineKeyboard(List.of(showMoreButton));
    }

    public Keyboard generateContinueVacancySearchingKeyboard() {
        List<KeyboardButtonContent> button = List.of(
                KeyboardButtonContent.standardButton(
                        InlineDataCode.CONTINUE_VACANCY_SEARCHING.buttonText(),
                        InlineDataCode.CONTINUE_VACANCY_SEARCHING.inlineButtonCode()
                )
        );

        return keyboardGenerator.buildInlineKeyboard(button);
    }
}
