package com.buildproof.service;

import com.buildproof.config.AppProperties;
import com.buildproof.web.ApiException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Sliding window, per user, in memory (NFR-07). If the API is ever scaled to several instances, move this to a
 * shared store such as Redis.
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MS = 60_000;

    private final int limit;
    private final LongSupplier clock;
    private final Map<UUID, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiter(AppProperties props) {
        this(props.rateLimit().perMinute(), System::currentTimeMillis);
    }

    RateLimiter(int limit, LongSupplier clock) {
        this.limit = limit;
        this.clock = clock;
    }

    public void check(UUID userId) {
        long now = clock.getAsLong();
        Deque<Long> q = hits.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= WINDOW_MS) q.pollFirst();
            if (q.size() >= limit) {
                int retry = (int) Math.max(1, (WINDOW_MS - (now - q.peekFirst()) + 999) / 1000);
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                        "Too many runs. You can run or submit " + limit + " times per minute. Try again in "
                                + retry + "s.", java.util.List.of(), retry);
            }
            q.addLast(now);
        }
    }
}
