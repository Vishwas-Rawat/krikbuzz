package com.krikbuzz.component;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chat rate limit (rule M5): a fan may send at most 5 messages in any 10 seconds.
 *
 * For each fan we keep the times of their recent messages. Before a new message we drop the
 * times older than 10 seconds; if 5 are still left, the new one is refused.
 * Example: messages at 0s, 1s, 2s, 3s, 4s → a 6th at 5s is refused. At 10s the 0s one is
 * older than 10 seconds, so one more is allowed.
 *
 * Kept in memory, so it works for one server. With 2 servers it would move to Redis.
 */
@Component
public class ChatRateLimiter {

    static final int MAX_MESSAGES = 5;
    static final long WINDOW_MS = 10_000;

    /** userId -> times (ms) of their recent messages, oldest first */
    private final Map<Long, Deque<Long>> sentTimes = new ConcurrentHashMap<>();

    /** true = the fan may send now (and this send is counted). false = too many, wait. */
    public boolean tryAcquire(Long userId, long nowMs) {
        Deque<Long> times = sentTimes.computeIfAbsent(userId, id -> new ArrayDeque<>());
        // One fan's two quick requests can come on two threads: lock only that fan's list
        synchronized (times) {
            while (!times.isEmpty() && nowMs - times.peekFirst() >= WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= MAX_MESSAGES) {
                return false;
            }
            times.addLast(nowMs);
            return true;
        }
    }
}
