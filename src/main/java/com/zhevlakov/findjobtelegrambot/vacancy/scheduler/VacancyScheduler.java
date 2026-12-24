package com.zhevlakov.findjobtelegrambot.vacancy.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

@Component
public class VacancyScheduler {

    private final static Integer PERMITS = 50;

    private final Semaphore rateLimiter = new Semaphore(PERMITS);

    @Scheduled(fixedDelayString = "${scheduler.delay}", timeUnit = TimeUnit.HOURS)
    void searchVacancies() {



        try (ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()) {{

        }}
    }

}
