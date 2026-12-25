package com.zhevlakov.findjobtelegrambot.vacancy.manager;

import java.util.List;

public record VacancyManagerAnswer(
        Integer vacancyNumber,
        List<String> errorList
) {
}
