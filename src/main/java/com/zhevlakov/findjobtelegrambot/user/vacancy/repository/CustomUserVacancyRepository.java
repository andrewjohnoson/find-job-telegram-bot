package com.zhevlakov.findjobtelegrambot.user.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import java.util.List;

public interface CustomUserVacancyRepository {
    int batchInsert(List<UserVacancy> userVacancies);
}
