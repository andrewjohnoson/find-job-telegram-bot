package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.function.BooleanSupplier;

@Service
public class VacancyDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(VacancyDeliveryService.class);
    private final UserVacancyService userVacancyService;

    public VacancyDeliveryService(UserVacancyService userVacancyService) {
        this.userVacancyService = userVacancyService;
    }

    public boolean sendNewVacancy(Long userVacancyId, BooleanSupplier send) {
        if (!send.getAsBoolean()) {
            log.warn("Не удалось отправить вакансию userVacancyId={}", userVacancyId);
            return false;
        }

        userVacancyService.markAsViewed(userVacancyId);
        return true;
    }
}
