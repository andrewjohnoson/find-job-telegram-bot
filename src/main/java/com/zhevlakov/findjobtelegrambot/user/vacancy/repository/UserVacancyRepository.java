package com.zhevlakov.findjobtelegrambot.user.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.VacancyStatus;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserVacancyRepository extends JpaRepository<UserVacancy, Long>, CustomUserVacancyRepository {
    @Query("""
        select uv from UserVacancy uv
        left join fetch uv.vacancy
        where uv.user.userId = :user_id
                and uv.status <> :status
        """)
    List<UserVacancy> findAllVisibleByUser(
            @Param("user_id") Long userId,
            @Param("status") VacancyStatus status,
            Pageable pager
        );

    @Query(
            """
        select uv from UserVacancy uv
        left join fetch uv.vacancy
        where uv.user.userId = :user_id
                and uv.status = :status
        """
    )
    List<UserVacancy> findAllByUserAndStatus(
            @Param("user_id") Long userId,
            @Param("status") VacancyStatus status,
            Pageable pager
    );

    @Query(
        """
        select uv from UserVacancy uv
        join fetch uv.vacancy
        where uv.isViewed = false
                and uv.user.userId = :user_id
                and uv.status = :status
        order by uv.vacancy.publicationDate desc
        limit :limit
        """
    )
    List<UserVacancy> getLimitedUserVacanciesByStatus(
            @Param("user_id") Long userId,
            @Param("status") VacancyStatus status,
            @Param("limit") int limit
    );

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(
        """
        update UserVacancy uv
        set uv.isViewed = true
        where uv.id in :ids
        """
    )
    void markAsViewed(@Param("ids") List<Long> userVacancyIds);

    @Query(
            """
            select uv from UserVacancy uv
            where uv.user.userId = :userId
                    and uv.vacancy.id in :vacancyIds
            """
    )
    List<UserVacancy> findExistingVacancies(
            @Param("userId") Long userId,
            @Param("vacancyIds") List<Long> vacancyIds
    );

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(
        """
        update UserVacancy uv
        set uv.isViewed = false
        where uv.user.userId = :userId
            and uv.status = :status
        """)
    void updateToNotViewed(
            @Param("userId") Long userId,
            @Param("status") VacancyStatus status
    );

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(
        """
        update UserVacancy uv
        set uv.isViewed = false
        where uv.user.userId = :userId
            and uv.vacancy.id = :vacancyId
        """
    )
    void updateToNotViewed(
            @Param("userId") Long userId,
            @Param("vacancyId") Long vacancyId
    );

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(
        """
        update UserVacancy uv
        set uv.status = :status
        where uv.user.userId = :userId
                and uv.vacancy.id = :vacancyId
        """
    )
    int changeUserVacancyStatus(
            @Param("userId") Long userId,
            @Param("vacancyId") Long vacancyId,
            @Param("status") VacancyStatus status
    );

    UserVacancy getUserVacancyByVacancy_Id(Long vacancyId);
    boolean existsByUser_UserIdAndVacancy_IdAndStatus(Long userId, Long vacancyId, VacancyStatus status);

    @Transactional
    @Modifying
    @Query(value =
        """
            insert into user_vacancy (is_viewed, status, user_id, vacancy_id)
                    values (:#{uv.viewed}, :#{uv.status}, :#{uv.user.userId}, :#{uv.vacancy.id})
                    on conflict (user_id, vacancy_id) do nothing
        """,
        nativeQuery = true)
    int insertIfNotExists(UserVacancy uv);
}
