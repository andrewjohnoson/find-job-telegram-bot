package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.function.BooleanSupplier;

@Service
public class VacancyDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(VacancyDeliveryService.class);
    private final UserService userService;
    private final UserVacancyService userVacancyService;

    public VacancyDeliveryService(UserService userService, UserVacancyService userVacancyService) {
        this.userService = userService;
        this.userVacancyService = userVacancyService;
    }

    public boolean sendNewVacancy(Long userId, Long userVacancyId, BooleanSupplier send) {
        if (!userService.isSearching(userId)) {
            return false;
        }

        if (!send.getAsBoolean()) {
            log.warn("Не удалось отправить вакансию userVacancyId={}", userVacancyId);
            return false;
        }

        userVacancyService.markAsViewed(userVacancyId);
        return true;
    }
}
