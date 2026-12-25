package com.zhevlakov.findjobtelegrambot.command.handler.vacancy;

import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.command.CommandHandler;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.command.handler.ContinueSearchingCommandHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SearchVacanciesCommandHandler implements CommandHandler {
    private final ContinueSearchingCommandHandler continueHandler;

    public SearchVacanciesCommandHandler(ContinueSearchingCommandHandler continueHandler) {
        this.continueHandler = continueHandler;
    }

    @Override
    public List<BotResponse> handle(Message message) {
        return continueHandler.handle(message);
    }

    @Override
    public CommandHandlerName getCommandHandlerName() {
        return CommandHandlerName.CONTINUE_SEARCH_VACANCIES;
    }
}
