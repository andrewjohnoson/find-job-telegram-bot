package com.zhevlakov.findjobtelegrambot.vacancy.scheduler;

import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDeliveryManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.*;

@Component
@ConditionalOnProperty(value = "scheduler.vacancy.searching.enabled", matchIfMissing = true)
public class VacancySearchScheduler {

    private final static Integer PERMITS = 50;
    private final static Integer USER_LIMIT = 50;

    private final Logger log = LoggerFactory.getLogger(VacancySearchScheduler.class);

    private final Semaphore rateLimiter = new Semaphore(PERMITS);
    private final UserService userService;
    private final VacancyDeliveryManager vacancyDeliveryManager;

    public VacancySearchScheduler(
            UserService userService,
            VacancyDeliveryManager vacancyDeliveryManager
    ) {
        this.userService = userService;
        this.vacancyDeliveryManager = vacancyDeliveryManager;
    }

    @Scheduled(fixedDelayString = "${scheduler.vacancy.searching.delay}")
    void searchVacancies() {
        Long lastUserId = 0L;
        Pageable next = PageRequest.of(0, USER_LIMIT);

        log.info("[{}] Вызван проектировщик VacancyScheduler", LocalDateTime.now());

        try (ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()) {
            while (true) {
                Slice<Long> userIdsPart = userService.findUserBySearchingParam(true, lastUserId, next);
                var userIds = userIdsPart.getContent();

                for (var userId : userIds) {
                    try {
                        rateLimiter.acquire();
                        executorService.submit(() -> {
                            try {
                                vacancyDeliveryManager.searchAndNotify(userId);
                            } catch (Exception e) {
                                log.error("Ошибка при сборе вакансий для userId={}", userId, e);
                            } finally {
                                rateLimiter.release();
                            }
                        });
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    } catch (RejectedExecutionException e) {
                        rateLimiter.release();
                        log.error("Не удалось запустить новый поток для userId={}", userId, e);
                    } catch (Exception e) {
                        log.error("Ошибка при сборе вакансий для userId={}", userId, e);
                    }
                }

                if (!userIdsPart.hasNext()) {
                    break;
                }

                lastUserId = userIds.getLast();
            }
        }
    }

}
