package com.zhevlakov.findjobtelegrambot.vacancy.scheduler;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "scheduler.vacancy.cleaner.enabled", matchIfMissing = true)
public class VacancyCleanerScheduler {
}
