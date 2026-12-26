package com.zhevlakov.findjobtelegrambot.command.handler.utility;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class CommandsCommandHandler implements CommandHandler {
    @Override
    public List<BotResponse> handle(Message message) {
        var userId = message.chat().id();
        var text = Arrays.stream(CommandHandlerName.values())
                .filter(command -> command.description() != null)
                .map(command -> "%s — %s".formatted(command.commandName(), command.description()))
                .collect(Collectors.joining("\n"));

        return List.of(BotResponse.post(userId, text));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.COMMANDS;
    }
}
