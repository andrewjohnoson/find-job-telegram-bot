package com.zhevlakov.findjobtelegrambot.command.handler.utility;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MenuCommandHandler implements CommandHandler {
    private final KeyboardGenerator keyboardGenerator;
    private final UserService userService;

    public MenuCommandHandler(KeyboardGenerator keyboardGenerator, UserService userService) {
        this.userService = userService;
        this.keyboardGenerator = keyboardGenerator;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();
        var user = userService.getUserById(userId);
        if (user.getState().isEditingQuery()) {
            return List.of(BotResponse.post(userId, "Сначала завершите или отмените создание запроса.",
                    keyboardGenerator.getReplyKeyboard(user)));
        }
        if (user.getState() == FsmStates.WATCH_FAVOURITE) {
            userService.changeUserState(userId, FsmStates.FREE);
        }
        return List.of(BotResponse.post(userId, "Выберите действие", keyboardGenerator.getMainMenuKeyboard(user)));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.MENU;
    }
}
