package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import com.zhevlakov.findjobtelegrambot.vacancy.repository.VacancyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VacancyService {

    private final VacancyRepository vacancyRepository;

    private final UserVacancyService userVacancyService;

    public VacancyService(VacancyRepository vacancyRepository,
                          UserVacancyService userVacancyService
    ) {
        this.vacancyRepository = vacancyRepository;
        this.userVacancyService = userVacancyService;
    }

    public Integer saveNewVacancies(Long userId, List<Vacancy> vacancies) {
        int newVacanciesAmount = 0;

        if (vacancies == null || vacancies.isEmpty()) {
            return newVacanciesAmount;
        }

        List<String> urls = vacancies.stream()
                .map(Vacancy::getUrl)
                .toList();

        vacancyRepository.batchInsert(vacancies);

        var vacanciesToLink = vacancyRepository.findByUrlIn(urls);

        if (!vacanciesToLink.isEmpty()) {
            newVacanciesAmount = userVacancyService.linkVacancies(userId, vacanciesToLink);
        }

        return newVacanciesAmount;
    }
}
