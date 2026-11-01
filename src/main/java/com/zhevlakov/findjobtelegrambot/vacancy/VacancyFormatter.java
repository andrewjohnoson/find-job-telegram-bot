package com.zhevlakov.findjobtelegrambot.vacancy;

import com.zhevlakov.findjobtelegrambot.user.query.UserQuery;
import com.zhevlakov.findjobtelegrambot.user.vacancy.UserVacancy;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.EmploymentType;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.Experience;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.WorkFormat;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

@Component
public class VacancyFormatter {
    public String parseHtml(String input) {
        if (input == null) {
            return "";
        }

        String cleanDescription = Jsoup.parse(input).text();
        if (cleanDescription.length() >= 400) {
            cleanDescription = cleanDescription.substring(0, 400) + "...";
        }

        return fixHtml(cleanDescription);
    }

    private String fixHtml(String input) {
        if (input == null) {
            return "";
        }

        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public String outputVacancy(Vacancy vacancy) {
        if (vacancy == null) {
            return "";
        }

        StringJoiner sj = new StringJoiner("\n", "", ".");

        String title = vacancy.getTitle();
        String company = vacancy.getCompany();
        String description = vacancy.getDescription();
        String city = vacancy.getCity();
        String experience = vacancy.getExperience();
        String workFormat = vacancy.getWorkFormat();
        String employmentType = vacancy.getEmploymentType();
        String salary = vacancy.getSalary();

        if (vacancy.getTitle() != null && !title.isBlank()) sj.add("<b>" + title + "</b>");
        if (company != null && !company.isBlank()) sj.add("<i>" + company + "</i>");
        if (description != null && !description.isBlank()) sj.add(description);
        if (city != null && !city.isBlank()) sj.add("<i>Город:</i> " + city);
        if (experience != null && !experience.isBlank()) sj.add("<i>Опыт работы:</i> " + experience);
        if (workFormat != null && !workFormat.isBlank()) sj.add("<i>Формат работы:</i> " + workFormat);
        if (employmentType != null && !employmentType.isBlank()) sj.add("<i>Тип занятости:</i> " + employmentType);
        if (salary != null && !salary.isBlank()) sj.add("<i>Зарплата от:</i> " + salary);

        return sj.toString();
    }

    public String outputUserVacancy(UserVacancy userVacancy) {
        if (userVacancy == null) {
            return "";
        }

        Vacancy vacancy = userVacancy.getVacancy();
        VacancyStatus status = userVacancy.getStatus();

        if (vacancy != null) {
            if (status.equals(VacancyStatus.FAVOURITE)) {
                return "⭐" + outputVacancy(vacancy);
            }

            if (status.equals(VacancyStatus.HIDDEN)) {
                return "\uD83E\uDEE3" + outputVacancy(vacancy);
            }

            return outputVacancy(vacancy);
        }
        return "";
    }
}
