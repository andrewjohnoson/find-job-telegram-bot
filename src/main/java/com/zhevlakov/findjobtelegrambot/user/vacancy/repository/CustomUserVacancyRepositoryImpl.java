package com.zhevlakov.findjobtelegrambot.user.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import jakarta.transaction.Transactional;
import org.jspecify.annotations.NonNull;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

@Component
public class CustomUserVacancyRepositoryImpl implements CustomUserVacancyRepository {

    private final JdbcTemplate jdbcTemplate;

    public CustomUserVacancyRepositoryImpl(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public int batchInsert(List<UserVacancy> userVacancies) {
        String sqlQuery =
                """
                    insert into user_vacancy (is_viewed, status, user_id, vacancy_id)
                        values (?, ?, ?, ?)
                        on conflict (user_id, vacancy_id) do nothing
                """;

        var result = jdbcTemplate.batchUpdate(sqlQuery,
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(
                            @NonNull PreparedStatement ps,
                            int i
                    ) throws SQLException {
                        var uv = userVacancies.get(i);

                        ps.setBoolean(1, uv.getViewed());
                        ps.setObject(2, uv.getStatus().name());
                        ps.setLong(3, uv.getUser().getUserId());
                        ps.setLong(4, uv.getVacancy().getId());
                    }

                    @Override
                    public int getBatchSize() {
                        return userVacancies.size();
                    }
                });


        return Arrays.stream(result).filter(number -> number == 1).sum();
    }
}
