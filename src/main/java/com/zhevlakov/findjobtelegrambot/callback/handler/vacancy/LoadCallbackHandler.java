package com.zhevlakov.findjobtelegrambot.callback.handler.vacancy;

import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.callback.CallbackContent;
import com.zhevlakov.findjobtelegrambot.callback.CallbackHandler;
import com.zhevlakov.findjobtelegrambot.callback.code.InlineDataCode;
import com.zhevlakov.findjobtelegrambot.command.handler.vacancy.ShowVacanciesCommandHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LoadCallbackHandler implements CallbackHandler {
    private final ShowVacanciesCommandHandler showVacancies;

    public LoadCallbackHandler(ShowVacanciesCommandHandler showVacancies) {
        this.showVacancies = showVacancies;
    }

    @Override
    public List<BotResponse> handle(CallbackContent callbackContent) {
        return showVacancies.show(callbackContent.chatId());
    }

    @Override
    public InlineDataCode queryCode() {
        return InlineDataCode.VACANCY_LOAD;
    }
}
