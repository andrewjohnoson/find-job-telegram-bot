package com.zhevlakov.findjobtelegrambot.command.limiter;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

class SearchRateLimiterTest {
    private static final Duration COOLDOWN = Duration.ofSeconds(30);

    @Test
    void returnsRemainingTimeOnlyForTheUserWhoSearched() {
        var limiter = new SearchRateLimiter(COOLDOWN);
        var start = Instant.now();
        assertEquals(Duration.ZERO, limiter.tryAcquire(1L));
        assertEquals(Duration.ZERO, limiter.tryAcquire(2L));

        var remaining = limiter.tryAcquire(1L);

        var elapsed = Duration.between(start, Instant.now());
        assertTrue(remaining.isPositive());
        assertTrue(remaining.compareTo(COOLDOWN) <= 0);
        assertTrue(remaining.compareTo(COOLDOWN.minus(elapsed)) >= 0);
    }

    @Test
    void allowsAnotherSearchAfterCooldownExpires() {
        var cooldown = Duration.ofMillis(100);
        var limiter = new SearchRateLimiter(cooldown);
        assertEquals(Duration.ZERO, limiter.tryAcquire(1L));

        await().pollDelay(cooldown).atMost(Duration.ofSeconds(2))
                .until(() -> limiter.tryAcquire(1L).isZero());
    }

    @Test
    void allowsOnlyOneConcurrentSearchForTheSameUser() throws Exception {
        var limiter = new SearchRateLimiter(COOLDOWN);
        var start = new CountDownLatch(1);
        var attempts = new ArrayList<Future<Duration>>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 32; i++) {
                attempts.add(executor.submit(() -> {
                    start.await();
                    return limiter.tryAcquire(1L);
                }));
            }
            start.countDown();

            int allowed = 0;
            for (var attempt : attempts) {
                if (attempt.get(5, TimeUnit.SECONDS).isZero()) {
                    allowed++;
                }
            }
            assertEquals(1, allowed);
        }
    }
}
