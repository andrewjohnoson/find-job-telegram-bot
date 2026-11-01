package com.zhevlakov.findjobtelegrambot.user.query;

import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.EmploymentType;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.Experience;
import com.zhevlakov.findjobtelegrambot.vacancy.query.converter.WorkFormat;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;

@Component
public class QueryFormatter {
    public String outputUserQuery(UserQuery userQuery) {
        StringJoiner sj = new StringJoiner(",\n", "", ".");

        String position = userQuery.getPosition();
        Set<Experience> experienceList = userQuery.getExperienceList();
        String city = userQuery.getCity();
        Set<WorkFormat> workFormatList = userQuery.getWorkFormatList();
        String salary = userQuery.getSalary();
        Set<EmploymentType> employmentTypeList = userQuery.getEmploymentTypeList();

        if (position != null)           sj.add("<i>Должность:</i> " + position);
        if (experienceList != null && !experienceList.isEmpty()) {
            String expText = experienceList.stream()
                    .map(Experience::getUiText)
                    .collect(Collectors.joining(", "));
            sj.add("<i>опыт:</i> " + expText);
        }
        if (city != null)               sj.add("<i>город:</i> " + city);
        if (workFormatList != null && !workFormatList.isEmpty()) {
            String workFormatText = workFormatList.stream()
                    .map(WorkFormat::getUiText)
                    .collect(Collectors.joining(", "));
            sj.add("<i>формат работы:</i> " + workFormatText);
        }
        if (salary != null)             sj.add("<i>желаемая зарплата:</i> " + salary);
        if (employmentTypeList != null && !employmentTypeList.isEmpty()) {
            String employmentTypeText = employmentTypeList.stream()
                    .map(EmploymentType::getUiText)
                    .collect(Collectors.joining(", "));
            sj.add("<i>тип занятости:</i> " + employmentTypeText);
        }

        return sj.toString();
    }
}
