package com.zhevlakov.findjobtelegrambot.vacancy;

import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VacancySyncService {
    private final VacancyService vacancyService;
    private final Logger log = LoggerFactory.getLogger(VacancySyncService.class);

    public VacancySyncService(VacancyService vacancyService) {
        this.vacancyService = vacancyService;
    }

    @Transactional
    public Integer syncWithDatabase(Long userId, List<Vacancy> vacancyDtoList) {
        if (vacancyDtoList == null || vacancyDtoList.isEmpty()) {
            log.debug("Список переданных вакансий пуст.");
            return 0;
        }

        int newVacanciesAmount = vacancyService.saveNewVacancies(userId, vacancyDtoList);
        log.info("Вакансии синхронизованы.");
        return newVacanciesAmount;
    }
}
