package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.model.Update;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseCallbackDispatcher;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponseDispatcher;
import com.zhevlakov.findjobtelegrambot.callback.CallbackDispatcher;
import com.zhevlakov.findjobtelegrambot.command.CommandDispatcher;
import com.zhevlakov.findjobtelegrambot.fsm.FsmDispatcher;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Semaphore;

@Component
public class UpdateHandler {
    private final CommandDispatcher commandDispatcher;
    private final CallbackDispatcher callbackDispatcher;
    private final UserService userService;
    private final FsmDispatcher fsmDispatcher;
    private final BotResponseDispatcher responseDispatcher;
    private final BotResponseCallbackDispatcher responseCallbackDispatcher;
    private final Logger log = LoggerFactory.getLogger(UpdateHandler.class);

    private final ExecutorService botUpdateExecutor;
    private final Set<Long> activeUsers;
    private final Semaphore globalSemaphore;

    private final static Integer PERMITS = 50;

    public UpdateHandler(
            CallbackDispatcher callbackDispatcher,
            CommandDispatcher commandDispatcher,
            UserService userService,
            FsmDispatcher fsmDispatcher,
            ExecutorService botUpdateExecutor,
            BotResponseDispatcher responseDispatcher,
            BotResponseCallbackDispatcher responseCallbackDispatcher
    ) {
        this.callbackDispatcher = callbackDispatcher;
        this.commandDispatcher = commandDispatcher;
        this.userService = userService;
        this.fsmDispatcher = fsmDispatcher;
        this.botUpdateExecutor = botUpdateExecutor;
        this.responseDispatcher = responseDispatcher;
        this.responseCallbackDispatcher = responseCallbackDispatcher;
        this.activeUsers = ConcurrentHashMap.newKeySet();
        this.globalSemaphore = new Semaphore(PERMITS);
    }

    public void handleUpdate(Update update) {
        var chatId = getChatId(update);
        if (chatId == null) {
            return;
        }

        if (!activeUsers.add(chatId)) {
            log.debug("Предыдущий запрос от пользователя userId={} ещё выыполняется. Необходимо подождать.", chatId);
            responseDispatcher.sendMessage(chatId, "Подождите, предыдущий запрос ещё обрабатывается...");
            return;
        }

        botUpdateExecutor.submit(() -> {
           try {
                globalSemaphore.acquire();
                try {
                    executeUpdate(update, chatId);
                } finally {
                    globalSemaphore.release();
                }
           } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
           } catch (Exception e) {
               log.error("Ошибка при попытке обработать обновление для пользователя userId={}", chatId, e);
           } finally {
               activeUsers.remove(chatId);
           }
        });
    }

    public void executeUpdate(Update update, Long chatId) {
        try {
            var botResponseList = process(update);
            responseDispatcher.sendResponses(botResponseList);
        } catch (NullPointerException e) {
            if (update.inlineQuery() != null) {
                return;
            }

            log.info("В одном из обработчиков возникло исключение NullPointerException. ", e);
            responseDispatcher.sendErrorMessage(chatId);
        } catch (Exception e) {
            if (update.inlineQuery() != null) {
                return;
            }

            log.error("Во время работы произошла ошибка", e);
            responseDispatcher.sendErrorMessage(chatId);
        }
    }

    public List<BotResponse> process(Update update) {
        if (update.callbackQuery() != null) {
            var callback = update.callbackQuery();
            var response = callbackDispatcher.processCallback(callback);
            responseCallbackDispatcher.updatingOrRemovingKeyboard(response, callback);
            return response;
        }

        if (update.message() != null) {
            var message = update.message();
            var chatId = message.chat().id();

            if (commandDispatcher.isCommand(message)) {
                return commandDispatcher.processCommand(message);
            }

            if (!userService.isUserFree(chatId)) {
                return BotResponse.asList(fsmDispatcher.processFsmCommand(message));
            }
        }

        return BotResponse.asList(BotResponse.post(update.message().chat().id(), "Рядовое сообщение."));
    }

    private Long getChatId(Update update) {
        if (update.message() != null && update.message().chat() != null) {
            return update.message().chat().id();
        }

        if (update.callbackQuery() != null && update.callbackQuery().from() != null) {
            return update.callbackQuery().from().id();
        }

        if (update.editedMessage() != null && update.editedMessage().chat() != null) {
            return update.editedMessage().chat().id();
        }

        return null;
    }
}
