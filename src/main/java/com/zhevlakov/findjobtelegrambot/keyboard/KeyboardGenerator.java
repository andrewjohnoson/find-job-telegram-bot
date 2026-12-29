package com.zhevlakov.findjobtelegrambot.keyboard;

import com.pengrad.telegrambot.model.request.*;
import com.zhevlakov.findjobtelegrambot.callback.code.userquery.QueryCode;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.zhevlakov.findjobtelegrambot.command.CommandHandlerName.*;

@Component
public class KeyboardGenerator {
    public ReplyKeyboardMarkup getReplyKeyboard(UserEntity user) {
        if (user.getState().isEditingQuery()) {
            return new ReplyKeyboardMarkup(CANCEL.buttonText()).resizeKeyboard(true);
        }
        if (user.getState() == FsmStates.WATCH_FAVOURITE) {
            return getFavouriteKeyboard();
        }
        return getMainMenuKeyboard(user);
    }

    public ReplyKeyboardMarkup getFavouriteKeyboard() {
        return new ReplyKeyboardMarkup(MENU.buttonText()).resizeKeyboard(true);
    }

    public ReplyKeyboardMarkup getMainMenuKeyboard(UserEntity user) {
        var query = user.getUserQuery();
        if (query == null || !query.hasPosition()) {
            return new ReplyKeyboardMarkup(NEW_QUERY.commandName(), FAVOURITE.commandName())
                    .resizeKeyboard(true);
        }

        var notifications = Boolean.TRUE.equals(user.getSearching()) ? STOP_SEARCHING : CONTINUE_SEARCHING;
        return new ReplyKeyboardMarkup(SEARCH_VACANCIES.buttonText(), CURRENT_QUERY.buttonText())
                .addRow(NEW_QUERY.buttonText(), FAVOURITE.buttonText())
                .addRow(notifications.buttonText())
                .resizeKeyboard(true);
    }

    public Keyboard getKeepPrevStateKeyboard(String data) {
        return new InlineKeyboardMarkup(
                new InlineKeyboardButton(QueryCode.NEXT.getButtonText())
                        .callbackData(QueryCode.NEXT.getExpCode() + ":" + data));
    }

    public InlineKeyboardMarkup buildInlineKeyboard(List<KeyboardButtonContent> buttonList) {
        InlineKeyboardButton[] buttons = buttonList.stream()
                .map(content -> {
                    var newButton = new InlineKeyboardButton(content.name());

                    if (content.url() != null) {
                        newButton.url(content.url());
                    } else {
                        newButton.callbackData(content.code());
                    }

                    return newButton;
                })
                .toArray(InlineKeyboardButton[]::new);

        InlineKeyboardButton[][] keyboard = alignKeyboard(buttons);
        return new InlineKeyboardMarkup(keyboard);
    }

    public InlineKeyboardMarkup buildInlineKeyboard(KeyboardProvider provider, Long chatId) {
        var settings = provider.getKeyboardSettings(chatId);
        var finalButtons = settings.getFinalButtons();

        InlineKeyboardButton[] buttons = finalButtons.stream()
                .map(content -> {
                    var newButton = new InlineKeyboardButton(content.name())
                            .callbackData(
                                    settings.inlineCode() + ":" + content.code()
                            );
                    if (content.url() != null) {
                        newButton.url(content.url());
                    }
                    return newButton;
                })
                .toArray(InlineKeyboardButton[]::new);

        InlineKeyboardButton[][] keyboard = alignKeyboard(buttons);

        return new InlineKeyboardMarkup(keyboard);
    }

    private InlineKeyboardButton[][] alignKeyboard(InlineKeyboardButton[] buttons) {
        int buttonsPerRow = 3;
        int rowCount = (int) Math.ceil((double) buttons.length / buttonsPerRow);

        InlineKeyboardButton[][] keyboard = new InlineKeyboardButton[rowCount][];

        for (int i = 0; i < rowCount; i++) {
            int from = i * buttonsPerRow;
            int to = Math.min(from + buttonsPerRow, buttons.length);

            keyboard[i] = new InlineKeyboardButton[to - from];

            System.arraycopy(
                    buttons,
                    from,
                    keyboard[i],
                    0,
                    to - from
            );
        }
        return keyboard;
    }
}
