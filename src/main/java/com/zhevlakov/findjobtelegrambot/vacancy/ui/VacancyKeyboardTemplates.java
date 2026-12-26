package com.zhevlakov.findjobtelegrambot.vacancy.ui;

import com.pengrad.telegrambot.model.request.Keyboard;
import com.zhevlakov.findjobtelegrambot.callback.code.InlineDataCode;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardButtonContent;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VacancyKeyboardTemplates {
    private final KeyboardGenerator keyboardGenerator;

    public VacancyKeyboardTemplates(KeyboardGenerator keyboardGenerator) {
        this.keyboardGenerator = keyboardGenerator;
    }

    public Keyboard loadMoreKeyboard() {
        KeyboardButtonContent showMoreButton = KeyboardButtonContent.standardButton(
                InlineDataCode.VACANCY_LOAD_MORE.buttonText(),
                InlineDataCode.VACANCY_LOAD_MORE.inlineButtonCode());

        return keyboardGenerator.buildInlineKeyboard(List.of(showMoreButton));
    }

    public Keyboard loadKeyboard() {
        KeyboardButtonContent showMoreButton = KeyboardButtonContent.standardButton(
                InlineDataCode.VACANCY_LOAD.buttonText(),
                InlineDataCode.VACANCY_LOAD.inlineButtonCode());

        return keyboardGenerator.buildInlineKeyboard(List.of(showMoreButton));
    }

    public Keyboard continueVacancySearchingKeyboard() {
        List<KeyboardButtonContent> button = List.of(
                KeyboardButtonContent.standardButton(
                        InlineDataCode.CONTINUE_VACANCY_SEARCHING.buttonText(),
                        InlineDataCode.CONTINUE_VACANCY_SEARCHING.inlineButtonCode()
                )
        );

        return keyboardGenerator.buildInlineKeyboard(button);
    }
}
