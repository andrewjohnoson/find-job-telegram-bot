package com.zhevlakov.findjobtelegrambot.vacancy;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VacancyMapper {
    private final VacancyFormatter vacancyFormatter;

    public VacancyMapper(
            VacancyFormatter vacancyFormatter
    ) {
        this.vacancyFormatter = vacancyFormatter;
    }

    public List<Vacancy> toDomain(List<VacancyDto> vacancyDtoList) {
        return vacancyDtoList.stream()
                .map(dto -> {
                    String fixedTitle = vacancyFormatter.parseHtml(dto.title());
                    String fixedDescription = vacancyFormatter.parseHtml(dto.description());
                    String fixedCompany = vacancyFormatter.parseHtml(dto.company());

                    Vacancy vacancy = new Vacancy();
                    vacancy.setTitle(fixedTitle);
                    vacancy.setDescription(fixedDescription);
                    vacancy.setCompany(fixedCompany);
                    vacancy.setSalary(dto.salary());
                    vacancy.setUrl(dto.url());
                    vacancy.setPublicationDate(dto.publicationDate());

                    return vacancy;
                }).toList();
    }
}
