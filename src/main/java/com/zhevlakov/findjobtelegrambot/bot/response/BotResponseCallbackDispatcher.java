package com.zhevlakov.findjobtelegrambot.bot.response;

import com.pengrad.telegrambot.model.CallbackQuery;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.request.DeleteMessage;
import com.pengrad.telegrambot.request.EditMessageText;
import com.zhevlakov.findjobtelegrambot.bot.TelegramMessageSenderService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BotResponseCallbackDispatcher {
    private final TelegramMessageSenderService senderService;

    public BotResponseCallbackDispatcher(TelegramMessageSenderService senderService) {
        this.senderService = senderService;
    }

    private void updatePrevKeyboard(CallbackQuery callbackQuery, BotResponse response) {
        var maybeMessage = callbackQuery.maybeInaccessibleMessage();
        if (maybeMessage instanceof Message message) {
            var lastText = message.text();
            var messageId = message.messageId();
            var chatId = callbackQuery.from().id();
            var editRequest = new EditMessageText(chatId, messageId, lastText)
                    .replyMarkup((InlineKeyboardMarkup) response.keyboard());
            senderService.changePrevMessage(editRequest);
        }
    }

    private void removeKeyboardFromPrev(CallbackQuery callbackQuery, BotResponse response) {
        var maybeMessage = callbackQuery.maybeInaccessibleMessage();
        if (maybeMessage instanceof Message message) {
            var keyboard = message.replyMarkup();

            boolean shouldRemove = (response == null) || response.removeKeyboard();

            if (keyboard != null && shouldRemove) {
                var lastText = message.text();
                var messageId = message.messageId();
                var chatId = callbackQuery.from().id();
                var editRequest = new EditMessageText(chatId, messageId, lastText);
                senderService.changePrevMessage(editRequest);
            }
        }
    }

    public void updatingOrRemovingKeyboard(List<BotResponse> response, CallbackQuery callback) {
        if (!response.isEmpty()) {
            BotResponse firstResponse = response.getFirst();
            if (firstResponse.updatePrevKeyboard()) {
                updatePrevKeyboard(callback, firstResponse);
            } else {
                removeKeyboardFromPrev(callback, firstResponse);
            }

            if (firstResponse.removePost()) {
                removePost(callback, firstResponse);
            }
        } else {
            removeKeyboardFromPrev(callback, null);
        }
    }

    private void removePost(CallbackQuery callbackQuery, BotResponse response) {
        var maybeMessage = callbackQuery.maybeInaccessibleMessage();
        if (maybeMessage instanceof Message message) {
            var messageId = message.messageId();
            var chatId = callbackQuery.from().id();
            var deleteMessage = new DeleteMessage(chatId, messageId);
            senderService.removeMessage(deleteMessage);
        }
    }
}
