package com.zhevlakov.findjobtelegrambot.bot;

import com.pengrad.telegrambot.request.AbstractSendRequest;

public interface MessageSenderService {
    boolean sendMessage(AbstractSendRequest<?> request);
}
