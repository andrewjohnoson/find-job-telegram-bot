package com.zhevlakov.findjobtelegrambot.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;

import java.util.List;

public interface CustomVacancyRepository {
    int batchInsert(List<Vacancy> vacancies);
}
