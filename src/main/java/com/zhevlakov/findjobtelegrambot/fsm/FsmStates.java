package com.zhevlakov.findjobtelegrambot.fsm;

public enum FsmStates {
    FREE,
    WATCH_FAVOURITE,
    ASK_POSITION,
    ASK_EXPERIENCE,
    ASK_CITY,
    ASK_WORK_FORMAT,
    ASK_SALARY,
    ASK_EMPLOYMENT_TYPE;

    public boolean isEditingQuery() {
        return this != FREE && this != WATCH_FAVOURITE;
    }
}
