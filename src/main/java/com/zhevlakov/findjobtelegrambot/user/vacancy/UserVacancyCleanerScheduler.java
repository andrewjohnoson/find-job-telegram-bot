package com.zhevlakov.findjobtelegrambot.user.vacancy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(name = "scheduler.user-vacancy.cleaner.enabled", matchIfMissing = true)
public class UserVacancyCleanerScheduler {

    private final UserVacancyService userVacancyService;
    private final Logger log = LoggerFactory.getLogger(UserVacancyCleanerScheduler.class);


    @Value("${scheduler.user-vacancy.cleaner.older-than}")
    private Integer interval;

    public UserVacancyCleanerScheduler(
            UserVacancyService userVacancyService
    ) {
        this.userVacancyService = userVacancyService;
    }

    @Scheduled(fixedDelayString = "${scheduler.user-vacancy.cleaner.delay}")
    public void cleanOldUserVacancies() {
        log.debug("[{}] Вызван проектировщик UserVacancyCleanerScheduler", LocalDateTime.now());

        try {
            var deleted = userVacancyService.deleteOlderThan(interval);
            log.info("Было удалено {} вакансий, связанных с пользователем.", deleted);
        } catch (IllegalArgumentException e) {
            log.debug("Произошла ошибка", e);
        }
    }
}
