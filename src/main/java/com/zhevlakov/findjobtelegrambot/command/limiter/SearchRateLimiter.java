package com.zhevlakov.findjobtelegrambot.command.limiter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class SearchRateLimiter {
    private final static long MAX_SIZE = 1_000;

    private final Duration cooldown;
    private final Cache<Long, Instant> cache;

    public SearchRateLimiter(
            @Value("${vacancy.search.cooldown}") Duration cooldown
    ) {
        this.cooldown = cooldown;
        this.cache = Caffeine.newBuilder()
                .maximumSize(MAX_SIZE)
                .expireAfterWrite(cooldown)
                .build();
    }

    public Duration tryAcquire(Long userId) {
        Instant value = cache.asMap().putIfAbsent(userId, Instant.now());
        if (value == null) {
            return Duration.ZERO;
        }

        return cooldown.minus(Duration.between(value, Instant.now()));
    }
}
