package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import com.zhevlakov.findjobtelegrambot.vacancy.filter.EmbeddingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VacancyFilterTest {

    @Mock
    private EmbeddingModel embeddingModel;

    @Mock
    private UserQueryService userQueryService;

    // проверяет, что название вакансии совпадает с запросом
    @Test
    void shouldFilterVacanciesUsingPositionFromRequestedUser() {
        Long userId = 42L;
        var userQuery = new UserQuery();
        userQuery.setPosition("Backend Java Developer");
        var unrelatedVacancy = new VacancyDto("QA Engineer", null, null, null, null, null, null);
        var relevantVacancy = new VacancyDto("Java Developer", null, null, null, null, null, null);

        // Orthogonal vectors score 0, and identical unit vectors score 1.
        float[] positionEmbedding = new float[384];
        positionEmbedding[0] = 1.0f;
        float[] unrelatedEmbedding = new float[384];
        unrelatedEmbedding[1] = 1.0f;

        when(userQueryService.getByChatId(userId)).thenReturn(userQuery);
        when(embeddingModel.embed("Backend Java Developer")).thenReturn(positionEmbedding);
        when(embeddingModel.embed(List.of("QA Engineer", "Java Developer")))
                .thenReturn(List.of(unrelatedEmbedding, positionEmbedding));
        var vacancyFilter = new VacancyFilter(new EmbeddingService(embeddingModel), userQueryService);

        var result = vacancyFilter.filterVacancy(List.of(unrelatedVacancy, relevantVacancy), null, userId);

        verify(userQueryService).getByChatId(userId);
        verify(embeddingModel).embed("Backend Java Developer");
        assertEquals(List.of(relevantVacancy), result);
    }
}
