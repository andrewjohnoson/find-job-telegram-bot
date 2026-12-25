package com.zhevlakov.findjobtelegrambot.command.handler;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.QueryFormatter;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CurrentQueryCommandHandler implements CommandHandler {
    private final UserService userService;
    private final UserQueryService queryService;
    private final QueryFormatter queryFormatter;

    public CurrentQueryCommandHandler(
            UserService userService,
            UserQueryService queryService,
            QueryFormatter queryFormatter
    ) {
        this.userService = userService;
        this.queryService = queryService;
        this.queryFormatter = queryFormatter;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        var chatId = message.chat().id();

        if (!userService.haveUser(chatId)) {
            return BotResponse.asList(BotResponse.error(chatId, "Произошла ошибка"));
        }

        if (!queryService.hasQuery(chatId)) {
            return BotResponse.asList(BotResponse.post(chatId, "Пользоватлеь не имеет запроса"));
        }

        var query = queryService.getByChatId(chatId);

        String queryText = queryFormatter.outputUserQuery(query);
        if (queryText == null || queryText.isEmpty() || queryText.equals(".")) {
            return BotResponse.asList(BotResponse.post(chatId, "Пользователь не имеет запроса"));
        }

        return BotResponse.asList(BotResponse.post(chatId, queryText));
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.CURRENT_QUERY;
    }
}
