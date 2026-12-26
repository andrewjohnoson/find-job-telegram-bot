package com.zhevlakov.findjobtelegrambot.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import jakarta.transaction.Transactional;
import org.jspecify.annotations.NonNull;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Repository
public class CustomVacancyRepositoryImpl implements CustomVacancyRepository {

    private final JdbcTemplate jdbcTemplate;

    public CustomVacancyRepositoryImpl(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public int batchInsert(List<Vacancy> vacancies) {
        String sqlQuery = """
                insert into vacancy (city, company, creation_date, description, employment_type, experience, publication_date, salary, title, url, work_format)
                    values (?, ?, now(), ?, ?, ?, ?, ?, ?, ?, ?)
                    on conflict (url) do nothing
                """;

        var result = jdbcTemplate.batchUpdate(sqlQuery,
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(
                            @NonNull PreparedStatement ps,
                            int i
                    ) throws SQLException {
                        var vacancy = vacancies.get(i);

                        ps.setString(1, vacancy.getCity());
                        ps.setString(2, vacancy.getCompany());
                        ps.setString(3, vacancy.getDescription());
                        ps.setString(4, vacancy.getEmploymentType());
                        ps.setString(5, vacancy.getExperience());
                        ps.setObject(6, vacancy.getPublicationDate());
                        ps.setString(7, vacancy.getSalary());
                        ps.setString(8, vacancy.getTitle());
                        ps.setString(9, vacancy.getUrl());
                        ps.setString(10, vacancy.getWorkFormat());
                    }

                    @Override
                    public int getBatchSize() {
                        return vacancies.size();
                    }
                }
        );

        return Arrays.stream(result).filter(number -> number == 1).sum();
    }
}
