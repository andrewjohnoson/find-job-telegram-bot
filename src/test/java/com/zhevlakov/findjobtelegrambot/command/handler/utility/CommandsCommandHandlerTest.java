package com.zhevlakov.findjobtelegrambot.command.handler.utility;

import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.zhevlakov.findjobtelegrambot.bot.response.BotResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommandsCommandHandlerTest {
    @Test
    void shouldListOnlyPublicCommandsWithDescriptions() {
        var message = mock(Message.class);
        var chat = mock(Chat.class);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(42L);

        var responses = new CommandsCommandHandler().handle(message);

        var expected = """
                /start — Начать работу с ботом
                /cancel — Отменить создание запроса
                /vacancies — Показать непросмотренные вакансии
                /show_cancelled — Показать скрытые вакансии
                /commands — Показать список команд
                /menu — Открыть главное меню
                /stop — Остановить периодический поиск вакансий
                /continue — Продолжить периодический поиск вакансий""";
        assertEquals(List.of(BotResponse.post(42L, expected)), responses);
    }
}
