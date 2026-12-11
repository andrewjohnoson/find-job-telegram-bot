package com.zhevlakov.findjobtelegrambot.vacancy.filter;

import com.zhevlakov.findjobtelegrambot.vacancy.VacancyDto;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class EmbeddingServiceTest {

    // проверяет, что выбираются вакансии с рейтингом > THRESHOLD (0.6)
    @Test
    void shouldKeepOnlyVacanciesScoringAboveThreshold() {
        var embeddingService = new EmbeddingService(mock(EmbeddingModel.class));
        var belowThreshold = new VacancyDto("QA Engineer", null, null, null, null, null, null);
        var atThreshold = new VacancyDto("Frontend Developer", null, null, null, null, null, null);
        var aboveThreshold = new VacancyDto("Java Developer", null, null, null, null, null, null);

        var result = embeddingService.filterSimilar(
                List.of(belowThreshold, atThreshold, aboveThreshold),
                new float[]{0.59f, 0.60f, 0.61f}
        );

        assertEquals(List.of(aboveThreshold), result);
    }
}
