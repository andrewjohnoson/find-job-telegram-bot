package com.zhevlakov.findjobtelegrambot.vacancy.playwrightscrapper;

import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDto;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HhPlaywrightScrapperTest {

    @Test
    void shouldParseHtmlAndReturnDto() throws IOException {
        String vacancySelector = "[data-qa=\"vacancy-serp__vacancy\"]";
        var resource = new ClassPathResource("/hh/jobs.html");
        var document = Jsoup.parse(resource.getFile(), "UTF-8");
        var vacancies = document.select(vacancySelector);

        assertEquals(2, vacancies.size());

        List<VacancyDto> response = new HhPlaywrightScrapper().parseHtml(vacancies);

        assertEquals(1, response.size());

        var vacancy = response.getFirst();
        assertEquals("Инженер-программист (Java)", vacancy.title());
        assertEquals("ООО Эвостар", vacancy.company());
    }

}