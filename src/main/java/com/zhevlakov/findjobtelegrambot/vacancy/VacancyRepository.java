package com.zhevlakov.findjobtelegrambot.vacancy;

import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.util.Pair;

import java.util.List;

public interface VacancyRepository extends JpaRepository<Vacancy, Long> {
//    @Query("select v from Vacancy v where (v.title, v.company) in :keys")
//    List<Vacancy> searchAllByFilter(
//            @Param("keys") List<Pair<String, String>> keys,
//            Pageable pager);

    List<Vacancy> findByUrlIn(List<String> urls);

    @Modifying
    @Transactional
    @Query(value =
        """
            insert into vacancy (city, company, creation_date, description, employment_type, experience, publication_date, salary, title, url, work_format)
                    values (:#{v.city}, :#{v.company}, :#{v.creationDate}, :#{v.description}, :#{v.employmentType}, :#{v.experience}, now(), :#{v.salary}, :#{v.title}, :#{v.url}, :#{v.workFormat})
                    on conflict (url) do nothing
        """,
            nativeQuery = true)
    int insertIfNotExists(Vacancy v);
}
