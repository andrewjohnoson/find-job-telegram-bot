package com.zhevlakov.findjobtelegrambot.command;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CommandDispatcher {
    private final Map<String, CommandHandler> commandHandlersMap;
    private final UserService userService;

    @Autowired
    public CommandDispatcher(
            List<CommandHandler> commandHandlers,
            UserService userService
    ) {
        this.commandHandlersMap = new HashMap<>();
        for (var handler : commandHandlers) {
            var name = handler.getCommandHandlerName();
            commandHandlersMap.put(name.commandName(), handler);
            commandHandlersMap.put(name.buttonText(), handler);
        }
        this.userService = userService;
    }

    public List<BotResponse> processCommand(Message message)
            throws NullPointerException {
        var chatId = message.chat().id();
        var commandValue = message.text();

        if (!userService.haveUser(chatId)
                && !commandValue.equals(CommandHandlerName.START.commandName())) {
            return BotResponse.asList(BotResponse.error(chatId, "Данная операция в данный момент не доступна."));
        }

        var commandHandler = commandHandlersMap.get(commandValue);
        if (commandHandler == null) {
            throw new IllegalArgumentException("Такой комманды нет в списке.");
        }

        return commandHandler.handle(message);
    }

    public boolean isCommand(Message message) {
        return message.text() != null && commandHandlersMap.containsKey(message.text());
    }
}
