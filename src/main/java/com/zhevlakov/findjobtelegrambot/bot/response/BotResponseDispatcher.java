package com.zhevlakov.findjobtelegrambot.bot.response;

import com.zhevlakov.findjobtelegrambot.bot.TelegramMessageSenderService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BotResponseDispatcher {
    private final TelegramMessageSenderService senderService;
    private final BotResponseMapper responseMapper;
    private final VacancyDeliveryService vacancyDeliveryService;

    public BotResponseDispatcher(
            TelegramMessageSenderService senderService,
            BotResponseMapper responseMapper,
            VacancyDeliveryService vacancyDeliveryService
    ) {
        this.senderService = senderService;
        this.responseMapper = responseMapper;
        this.vacancyDeliveryService = vacancyDeliveryService;
    }

    public void sendResponses(List<BotResponse> botResponseList) {
        for (BotResponse botResponse : botResponseList) {
            if (botResponse.updatePrevKeyboard()) {
                continue;
            }
            var request = responseMapper.toRequest(botResponse);
            if (botResponse.newUserVacancyId() == null) {
                senderService.sendMessage(request);
            } else if (!vacancyDeliveryService.sendNewVacancy(
                    botResponse.chatId(), botResponse.newUserVacancyId(), () -> senderService.sendMessage(request))) {
                break;
            }
        }
    }

    public void sendMessage(Long chatId, String message) {
        senderService.sendMessage(responseMapper.toRequest(
                BotResponse.post(chatId, message)
        ));
    }

    public void sendErrorMessage(Long userId) {
        senderService.sendMessage(responseMapper.toRequest(
                BotResponse.post(userId, "Произошла ошибка.")
        ));
    }
}
