package com.zhevlakov.findjobtelegrambot.vacancy.provider.remotive;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RemotiveResponseTest {

    // Проверят, что считывается json и преобразуется в dto корректно
    @Test
    void shouldReadAndMapJobWithoutSalary() throws IOException {
        var resource = new ClassPathResource("remotive/jobs.json");
        var response = JsonMapper.builder().build()
                .readValue(resource.getContentAsByteArray(), RemotiveResponse.class);

        assertEquals(1, response.jobs().size());

        var vacancy = new RemotiveMapper().toDto(response.jobs().getFirst());

        assertEquals("Java Developer", vacancy.title());
        assertEquals("https://example.com/jobs/java-developer", vacancy.url());
        assertEquals("Development of backend services", vacancy.description());
        assertEquals("Example GmbH", vacancy.company());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 30), vacancy.publicationDate());
        assertEquals("Remotive", vacancy.jobHuntingWebsite());
        assertNull(vacancy.salary());
    }
}
