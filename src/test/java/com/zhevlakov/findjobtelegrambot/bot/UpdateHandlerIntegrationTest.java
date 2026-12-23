package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.utility.BotUtils;
import com.zhevlakov.findjobtelegrambot.command.CommandHandlerName;
import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.query.UserQueryService;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.EmploymentType;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.Experience;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.WorkFormat;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Set;
import java.util.concurrent.ExecutorService;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@Transactional
class UpdateHandlerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @MockitoBean
    private TelegramBot telegramBot;

    @MockitoBean
    private EmbeddingModel embeddingModel;

    @MockitoBean
    private TelegramMessageSenderService senderService;

    @MockitoBean
    private ExecutorService botUpdateExecutor;

    @Autowired
    private UserService userService;

    @Autowired
    private UpdateHandler updateHandler;

    @Autowired
    private UserQueryService userQueryService;

    @Autowired
    private EntityManager entityManager;

    // Проверка работы диалога формирования запроса
    @Test
    void shouldPassDialog() {
        Long userId = TemplateQueryData.userId;
        var user = userService.createNewUser(userId, "test1");

        assertFalse(user.getSearching());
        var templateQuery = new UserQuery(null, TemplateQueryData.position, TemplateQueryData.experienceSet,
                TemplateQueryData.city, TemplateQueryData.workFormatSet, TemplateQueryData.salary, TemplateQueryData.employmentTypeSet, user);

        // Начало формирования запроса
        updateHandler.process(createMessageUpdate(userId, CommandHandlerName.NEW_QUERY.commandName()));

        // Проверяем, что метод start в wizardService моменял состояние FSM пользователя
        assertEquals(FsmStates.ASK_POSITION, user.getState());
        // и создал запрос
        var query = user.getUserQuery();
        assertNotNull(query);

        // Ввод желаемой должности
        updateHandler.process(createMessageUpdate(userId, TemplateQueryData.position));
        assertEquals(FsmStates.ASK_EXPERIENCE, user.getState());
        assertEquals(TemplateQueryData.position, query.getPosition());

        // Проверка срабатывания inline-кнопок при выборе опыта
        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.from_one_to_three_exp));
        assertEquals(FsmStates.ASK_EXPERIENCE, user.getState());

        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.no_exp));
        assertEquals(FsmStates.ASK_EXPERIENCE, user.getState());

        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.exp_next));
        assertEquals(FsmStates.ASK_CITY, user.getState());
        assertEquals(TemplateQueryData.experienceSet, query.getExperienceList());

        // Ввод города
        updateHandler.process(createMessageUpdate(userId, TemplateQueryData.city));
        assertEquals(FsmStates.ASK_WORK_FORMAT, user.getState());
        assertEquals(TemplateQueryData.city, query.getCity());

        // Проверка срабатывания inline-кнопок при выборе формата работы
        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.remote_wft));
        assertEquals(FsmStates.ASK_WORK_FORMAT, user.getState());

        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.wft_next));
        assertEquals(FsmStates.ASK_SALARY, user.getState());
        assertEquals(TemplateQueryData.workFormatSet, query.getWorkFormatList());

        // Ввод ошибочной зарплаты
        updateHandler.process(createMessageUpdate(userId, TemplateQueryData.errorSalary));
        assertEquals(FsmStates.ASK_SALARY, user.getState());
        assertNull(query.getSalary());

        // Ввод зарплаты
        updateHandler.process(createMessageUpdate(userId, TemplateQueryData.salary));
        assertEquals(FsmStates.ASK_EMPLOYMENT_TYPE, user.getState());
        assertEquals(TemplateQueryData.salary, query.getSalary());

        // Нажатие на кнопку "продолжить"
        updateHandler.process(createCallbackUpdate(userId, TemplateQueryData.empl_next));
        assertEquals(FsmStates.FREE, user.getState());

        assertEquals(TemplateQueryData.employmentTypeSet, query.getEmploymentTypeList());

        // Сброс Persistence Context
        entityManager.flush();
        entityManager.clear();

        // Запрос запроса и пользователя из БД
        var savedQuery = userQueryService.getByChatId(userId);

        // Проверка сохраненного статуса пользователя
        assertEquals(FsmStates.FREE, userService.getUserById(userId).getState());
        // Проверка, что база присвоила запросу идентификатор
        assertNotNull(savedQuery.getId());
        assertTrue(userService.isSearching(userId));

        updateHandler.process(createMessageUpdate(userId, "/stop"));
        assertFalse(userService.isSearching(userId));
        updateHandler.process(createMessageUpdate(userId, "/continue"));
        assertTrue(userService.isSearching(userId));
        updateHandler.process(createMessageUpdate(userId, CommandHandlerName.NEW_QUERY.commandName()));
        assertFalse(userService.isSearching(userId));
        updateHandler.process(createMessageUpdate(userId, "/continue"));
        assertFalse(userService.isSearching(userId));
        updateHandler.process(createMessageUpdate(userId, "/cancel"));
        assertFalse(userService.isSearching(userId));

        // Проверка сохранённого запроса
        assertThat(savedQuery)
                .usingRecursiveComparison()
                .ignoringFields("id", "userEntity")
                .isEqualTo(templateQuery);
    }

    private Update createMessageUpdate(Long userId, String text) {
        return BotUtils.parseUpdate("""
            {
                "message": {
                    "message_id": 1,
                    "chat": {
                        "id": %d,
                        "type": "private"
                    },
                    "text": "%s"
                }
            }
            """.formatted(userId, text));
    }

    private Update createCallbackUpdate(Long userId, String data) {
        return BotUtils.parseUpdate("""
            {
                "callback_query": {
                    "from": {
                        "id": %d
                    },
                    "data": "%s"
                }
            }
            """.formatted(userId, data));
    }

    private static class TemplateQueryData {
        private static final Long userId = 1L;
        private static final String position = "Java Developer";
        private static final Set<Experience> experienceSet =
                Set.of(Experience.FROM_1_TO_3, Experience.NO_EXPERIENCE);
        private static final String city = "Минск";
        private static final Set<WorkFormat> workFormatSet = Set.of(WorkFormat.REMOTE);
        private static final String errorSalary = "f2200";
        private static final String salary = "2200";
        private static final Set<EmploymentType> employmentTypeSet = Set.of();

        private static final String from_one_to_three_exp = "exp:FROM_1_TO_3";
        private static final String no_exp = "exp:NO_EXPERIENCE";
        private static final String exp_next = "exp:next";
        private static final String remote_wft = "wft:REMOTE";
        private static final String wft_next = "wft:next";
        private static final String empl_next = "empl:next";
    }
}
