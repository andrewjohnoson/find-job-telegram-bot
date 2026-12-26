package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.vacancy.scheduler.SchedulerConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class UserVacancyCleanerSchedulerTest {
    private final UserVacancyService service = mock(UserVacancyService.class);
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(SchedulerConfiguration.class, UserVacancyCleanerScheduler.class)
            .withBean(PropertySourcesPlaceholderConfigurer.class)
            .withBean(UserVacancyService.class, () -> service)
            .withPropertyValues(
                    "scheduler.user-vacancy.cleaner.delay=50ms",
                    "scheduler.user-vacancy.cleaner.older-than=17"
            );

    @Test
    void shouldRunRepeatedlyWithConfiguredRetentionDays() {
        context.withPropertyValues("scheduler.user-vacancy.cleaner.enabled=true").run(ctx -> {
            assertThat(ctx).hasSingleBean(UserVacancyCleanerScheduler.class);
            verify(service, timeout(3000).atLeast(2)).deleteOlderThan(17);
        });
    }

    @Test
    void shouldNotRegisterDisabledCleaner() {
        context.withPropertyValues("scheduler.user-vacancy.cleaner.enabled=false").run(ctx -> {
            assertThat(ctx).doesNotHaveBean(UserVacancyCleanerScheduler.class);
            verifyNoInteractions(service);
        });
    }
}
