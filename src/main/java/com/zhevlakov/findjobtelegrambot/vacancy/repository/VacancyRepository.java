package com.zhevlakov.findjobtelegrambot.vacancy.repository;

import com.zhevlakov.findjobtelegrambot.vacancy.Vacancy;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VacancyRepository extends JpaRepository<Vacancy, Long>, CustomVacancyRepository {
    List<Vacancy> findByUrlIn(List<String> urls);
}
