package com.zhevlakov.findjobtelegrambot.command.handler;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.keyboard.KeyboardGenerator;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.QueryFsmWizardService;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CancelCommandHandler implements CommandHandler {
    private final UserService userService;
    private final KeyboardGenerator keyboardGenerator;
    private final QueryFsmWizardService wizardService;

    public CancelCommandHandler(
            UserService userService,
            KeyboardGenerator keyboardGenerator,
            QueryFsmWizardService wizardService
    ) {
        this.userService = userService;
        this.keyboardGenerator = keyboardGenerator;
        this.wizardService = wizardService;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var chatId = message.chat().id();
        var user = userService.getUserById(chatId);
        if (!user.getState().isEditingQuery()) {
            var keyboard = keyboardGenerator.getReplyKeyboard(user);
            return BotResponse.asList(BotResponse.error(chatId, "Вы не создаёте запрос в данный момент.", keyboard));
        }

        return BotResponse.asList(wizardService.cancel(chatId));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.CANCEL;
    }
}
