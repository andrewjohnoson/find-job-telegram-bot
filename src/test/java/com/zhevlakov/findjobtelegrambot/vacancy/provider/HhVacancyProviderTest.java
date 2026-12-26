package com.zhevlakov.findjobtelegrambot.vacancy.provider;

import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import com.zhevlakov.findjobtelegrambot.vacancy.playwrightscrapper.HhPlaywrightScrapper;
import com.zhevlakov.findjobtelegrambot.vacancy.query.mapper.HhQueryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HhVacancyProviderTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withBean(HhPlaywrightScrapper.class, () -> mock(HhPlaywrightScrapper.class))
            .withBean(HhQueryBuilder.class, () -> mock(HhQueryBuilder.class))
            .withBean(UserQueryService.class, () -> mock(UserQueryService.class))
            .withUserConfiguration(HhVacancyProvider.class);

    @Test
    void hhRequiresExplicitOptIn() {
        context.run(ctx -> assertThat(ctx).doesNotHaveBean(VacancyProvider.class));
        context.withPropertyValues("vacancy.providers.hh.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(VacancyProvider.class));
        context.withPropertyValues("vacancy.providers.hh.enabled=true")
                .run(ctx -> assertThat(ctx).hasSingleBean(VacancyProvider.class));
    }
}
