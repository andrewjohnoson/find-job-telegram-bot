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
public class StopSearchingCommandHandler implements CommandHandler {
    private final UserService userService;
    private final KeyboardGenerator keyboardGenerator;

    public StopSearchingCommandHandler(UserService userService, KeyboardGenerator keyboardGenerator) {
        this.keyboardGenerator = keyboardGenerator;
        this.userService = userService;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();
        var text = userService.stopSearching(userId)
                ? "Поиск вакансий остановлен." : "Поиск вакансий уже остановлен.";
        var keyboard = keyboardGenerator.getReplyKeyboard(userService.getUserById(userId));
        return BotResponse.asList(BotResponse.post(userId, text, keyboard));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.STOP_SEARCHING;
    }
}
