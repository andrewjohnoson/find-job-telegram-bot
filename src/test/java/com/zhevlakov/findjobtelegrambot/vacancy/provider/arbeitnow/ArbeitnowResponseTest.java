package com.zhevlakov.findjobtelegrambot.vacancy.provider.arbeitnow;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class ArbeitnowResponseTest {

    // Проверят, что считывается json и преобразуется в dto корректно
    @Test
    void shouldReadAndMapJobWithoutTag() throws IOException {
        var resource = new ClassPathResource("/arbeitnow/jobs.json");
        var response = JsonMapper.builder().build()
                .readValue(resource.getContentAsByteArray(), ArbeitnowResponse.class);

        assertEquals(1, response.jobs().size());

        var vacancy = new ArbeitnowMapper().toDto(response.jobs().getFirst());

        assertEquals("Java Developer", vacancy.title());
        assertEquals("Разработка backend-сервисов", vacancy.description());
        assertEquals("https://example.com/jobs/java-developer", vacancy.url());
        assertEquals("Example GmbH", vacancy.company());
    }
}