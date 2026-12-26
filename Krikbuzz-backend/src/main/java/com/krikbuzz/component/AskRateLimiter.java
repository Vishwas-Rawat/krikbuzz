package com.krikbuzz.component;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Ask the match" is open to everyone (no login), and each question costs an AI call.
 * So we limit by the asker's IP address: at most 10 questions in 30 seconds
 * (enough for a real fan, and for an automated test that asks a few questions).
 * Same idea as ChatRateLimiter: keep recent times, drop the old ones, count what's left.
 */
@Component
public class AskRateLimiter {

    static final int MAX_QUESTIONS = 10;
    static final long WINDOW_MS = 30_000;

    private final Map<String, Deque<Long>> askedTimes = new ConcurrentHashMap<>();

    public boolean tryAcquire(String ip, long nowMs) {
        Deque<Long> times = askedTimes.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && nowMs - times.peekFirst() >= WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= MAX_QUESTIONS) {
                return false;
            }
            times.addLast(nowMs);
            return true;
        }
    }
}
