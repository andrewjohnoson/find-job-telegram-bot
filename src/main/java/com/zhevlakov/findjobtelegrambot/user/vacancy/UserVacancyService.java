package com.zhevlakov.findjobtelegrambot.user.vacancy;

import com.zhevlakov.findjobtelegrambot.user.UserEntity;
import com.zhevlakov.findjobtelegrambot.user.UserService;
import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancySearchFilter;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class UserVacancyService {
    private static final int PAGE_SIZE = 5;
    private static final int PAGE_NUM = 0;
    private static final int VACANCY_AMOUNT_LIMIT = 5;

    private final UserVacancyRepository userVacancyRepository;
    private final UserService userService;

    private final Logger log = LoggerFactory.getLogger(UserVacancyService.class);

    public UserVacancyService(
            UserVacancyRepository userVacancyRepository,
            UserService userService
    ) {
        this.userVacancyRepository = userVacancyRepository;
        this.userService = userService;
    }

    public List<UserVacancy> getVisibleUserVacanciesByFilter(
            VacancySearchFilter filter,
            Long userId
    ) {
        Pageable pager = getPager(filter);

        return userVacancyRepository.findAllVisibleByUser(userId, VacancyStatus.HIDDEN, pager);
    }

    public boolean hasStatus(Long userId, Long vacancyId, VacancyStatus status) {
        return userVacancyRepository.existsByUser_UserIdAndVacancy_IdAndStatus(userId, vacancyId, status);
    }

    public List<UserVacancy> getUserVacanciesByStatus(
            VacancySearchFilter filter,
            Long userId,
            VacancyStatus status
    ) {
        Pageable pager = getPager(filter);

        return userVacancyRepository.findAllByUserAndStatus(userId, status, pager);
    }

    public void changeVacancyStatus(
            Long userId,
            Long vacancyId,
            VacancyStatus status
    ) {
        userVacancyRepository.changeUserVacancyStatus(userId, vacancyId, status);
    }

    @Transactional
    public Integer linkVacancies(Long userId, List<Vacancy> vacancies) {
        int newVacancyAmount = 0;
        List<Long> vacancyIds = vacancies.stream().map(Vacancy::getId).toList();

        List<UserVacancy> existingUserVacancyList = userVacancyRepository.
                findExistingVacancies(userId, vacancyIds);

        Set<Long> existingVacancyIds = existingUserVacancyList.stream()
                .map(vacancy -> vacancy.getVacancy().getId())
                .collect(Collectors.toSet());

        List<UserVacancy> newVacancies = new ArrayList<>();

        UserEntity user = userService.getUserById(userId);

        for (Vacancy vacancy : vacancies) {
            if (!existingVacancyIds.contains(vacancy.getId())) {
                UserVacancy userVacancy = new UserVacancy(
                        null,
                        user,
                        vacancy,
                        VacancyStatus.FREE,
                        false
                );
                newVacancies.add(userVacancy);
            }
        }

        log.info("Новые вакансии для пользователя = {}: {}", userId, newVacancies);

        if (!newVacancies.isEmpty()) {
            newVacancyAmount = newVacancies.stream().mapToInt(userVacancyRepository::insertIfNotExists).sum();
            log.info("Для пользователя userId={} сохранено {} новых вакансий", userId, newVacancies.size());
        }

        return newVacancyAmount;
    }

    public List<UserVacancy> findUnviewedVacancies(Long userId) {
        return userVacancyRepository.getLimitedUserVacanciesByStatus(
                userId, VacancyStatus.FREE, VACANCY_AMOUNT_LIMIT);
    }

    public void markAsViewed(Long userVacancyId) {
        userVacancyRepository.markAsViewed(List.of(userVacancyId));
    }

    @Transactional
    public List<UserVacancy> getNewUserVacancies(Long userId) {
        List<UserVacancy> newUserVacancies = findUnviewedVacancies(userId);
        makeVacanciesViewed(newUserVacancies, userId);
        return newUserVacancies;
    }

    @Transactional
    public List<UserVacancy> getFavouriteUserVacancies(Long userId) {
        List<UserVacancy> favouriteUserVacancies =
                userVacancyRepository.getLimitedUserVacanciesByStatus(
                        userId, VacancyStatus.FAVOURITE, VACANCY_AMOUNT_LIMIT);
        makeVacanciesViewed(favouriteUserVacancies, userId);
        return favouriteUserVacancies;
    }

    public void makeVisible(Long userId, VacancyStatus status) {
        userVacancyRepository.updateToNotViewed(userId, status);
    }

    public void makeVisible(Long userId, Long vacancyId) {
        userVacancyRepository.updateToNotViewed(userId, vacancyId);
    }

    @Transactional
    public void changeStatusAndMakeVisible(Long userId, Long vacancyId, VacancyStatus status) {
        changeVacancyStatus(userId, vacancyId, status);
        makeVisible(userId, vacancyId);
    }

    private void makeVacanciesViewed(List<UserVacancy> userVacancyList, Long userId) {
        userVacancyList.forEach(uv -> uv.setViewed(true));
        List<Long> uvIds = userVacancyList.stream()
                .map(uv -> uv.getVacancy().getId())
                .toList();

        log.info("Помечены прочитанными вакансии для пользователя {} (ids): {}", userId, uvIds);
    }

    private Pageable getPager(VacancySearchFilter filter) {
        int pageSize = filter.pageSize() != null ? filter.pageSize() : PAGE_SIZE;
        int pageNum = filter.pageNum() != null ? filter.pageNum() : PAGE_NUM;

        return Pageable
                .ofSize(pageSize)
                .withPage(pageNum);
    }
}
