package com.zhevlakov.findjobtelegrambot;

import com.pengrad.telegrambot.TelegramBot;
import com.zhevlakov.findjobtelegrambot.bot.TelegramMessageSenderService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.ExecutorService;

@SpringBootTest
@Testcontainers
class FindJobTelegramBotApplicationTests {

    @MockitoBean
    private EmbeddingModel embeddingModel;

    @MockitoBean
    private TelegramBot telegramBot;

    @MockitoBean
    private TelegramMessageSenderService senderService;

    @MockitoBean
    private ExecutorService botUpdateExecutor;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @Test
    void contextLoads() {
    }


    @Test
    void testCiWithFailedTest() {
        fail();
    }
}
