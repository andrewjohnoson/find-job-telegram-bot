package com.zhevlakov.findjobtelegrambot.command.handler;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ContinueSearchingCommandHandler implements CommandHandler {
    private final UserService userService;
    private final KeyboardGenerator keyboardGenerator;

    public ContinueSearchingCommandHandler(UserService userService, KeyboardGenerator keyboardGenerator) {
        this.keyboardGenerator = keyboardGenerator;
        this.userService = userService;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();
        var text = switch (userService.startSearching(userId)) {
            case STARTED -> "Поиск вакансий возобновлён.";
            case ALREADY_SEARCHING -> "Поиск вакансий уже выполняется.";
            case NO_QUERY -> "Сначала создайте поисковый запрос.";
            case EDITING_QUERY -> "Сначала завершите создание запроса.";
            case NOT_SEARCHING -> "Войдите в режим поиска";
        };
        var keyboard = keyboardGenerator.getReplyKeyboard(userService.getUserById(userId));
        return BotResponse.asList(BotResponse.post(userId, text, keyboard));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.CONTINUE_SEARCHING;
    }
}
