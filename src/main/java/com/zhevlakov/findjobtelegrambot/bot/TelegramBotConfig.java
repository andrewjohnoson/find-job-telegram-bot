package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.TelegramBot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class TelegramBotConfig {

    @Bean
    public TelegramBot telegramBot (
            @Value("${bot.api.token}") String botToken
    ) {
        return new TelegramBot(botToken);
    }

    @Bean(destroyMethod = "close")
    public ExecutorService botUpdateExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
