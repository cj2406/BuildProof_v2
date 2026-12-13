package com.buildproof.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.buildproof.web.ApiException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    @Test
    void blocksAfterLimitAndRecoversAfterWindow() {
        AtomicLong now = new AtomicLong(1_000_000);
        RateLimiter limiter = new RateLimiter(3, now::get);
        UUID user = UUID.randomUUID();
        for (int i = 0; i < 3; i++) assertDoesNotThrow(() -> limiter.check(user));
        ApiException ex = assertThrows(ApiException.class, () -> limiter.check(user));
        assertEquals(429, ex.getStatus().value());

        now.addAndGet(60_001);
        assertDoesNotThrow(() -> limiter.check(user));
    }

    @Test
    void usersAreIndependent() {
        RateLimiter limiter = new RateLimiter(1, () -> 5L);
        limiter.check(UUID.randomUUID());
        assertDoesNotThrow(() -> limiter.check(UUID.randomUUID()));
    }
}
