package com.zhevlakov.findjobtelegrambot.command;

public enum CommandHandlerName {
    START("/start", "Начать работу с ботом"),
    CANCEL("/cancel", "Отменить создание запроса"),
    TEST("/test"),
    VACANCIES("/vacancies", "Показать непросмотренные вакансии"),
    SHOW_CANCELLED("/show_cancelled", "Показать скрытые вакансии"),
    COMMANDS("/commands", "Показать список команд"),
    MENU("/menu", "Открыть главное меню"),
    NEW_QUERY("Новый запрос"),
    CURRENT_QUERY("Показать текущий запрос"),
    FAVOURITE("Избранное"),
    SEARCH_VACANCIES("Искать"),
    CONTINUE_SEARCH_VACANCIES("Продолжить поиск"),
    STOP_SEARCHING("/stop", "Остановить периодический поиск вакансий"),
    CONTINUE_SEARCHING("/continue", "Продолжить периодический поиск вакансий");

    private final String commandName;
    private final String description;

    CommandHandlerName(String commandName) {
        this(commandName, null);
    }

    CommandHandlerName(String commandName, String description) {
        this.description = description;
        this.commandName = commandName;
    }

    public String commandName() {
        return commandName;
    }

    public String description() {
        return description;
    }
}
