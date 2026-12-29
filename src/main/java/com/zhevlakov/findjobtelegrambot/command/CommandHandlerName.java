package com.zhevlakov.findjobtelegrambot.command;

public enum CommandHandlerName {
    START("/start", "Начать работу с ботом"),
    CANCEL("/cancel", "Отменить создание запроса", "Отменить"),
    TEST("/test"),
    VACANCIES("/vacancies", "Показать непросмотренные вакансии"),
    SHOW_CANCELLED("/show_cancelled", "Показать скрытые вакансии"),
    COMMANDS("/commands", "Показать список команд"),
    MENU("/menu", "Открыть главное меню", "⬅️ Главное меню"),
    NEW_QUERY("Новый запрос", null, "✏️ Изменить запрос"),
    CURRENT_QUERY("Показать текущий запрос", null, "📋 Мой запрос"),
    FAVOURITE("Избранное", null, "⭐ Избранное"),
    SEARCH_VACANCIES("Искать", null, "Искать сейчас"),
    CONTINUE_SEARCH_VACANCIES("Продолжить поиск"),
    STOP_SEARCHING("/stop", "Остановить периодический поиск вакансий", "🔕 Отключить уведомления"),
    CONTINUE_SEARCHING("/continue", "Продолжить периодический поиск вакансий", "🔔 Включить уведомления");

    private final String commandName;
    private final String description;
    private final String buttonText;

    CommandHandlerName(String commandName) {
        this(commandName, null);
    }

    CommandHandlerName(String commandName, String description) {
        this(commandName, description, commandName);
    }

    CommandHandlerName(String commandName, String description, String buttonText) {
        this.buttonText = buttonText;
        this.description = description;
        this.commandName = commandName;
    }

    public String commandName() {
        return commandName;
    }

    public String buttonText() {
        return buttonText;
    }

    public String description() {
        return description;
    }
}
