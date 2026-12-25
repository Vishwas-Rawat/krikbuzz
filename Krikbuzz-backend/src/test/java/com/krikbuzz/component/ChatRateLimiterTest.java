package com.krikbuzz.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rule M5: at most 5 messages in any 10 seconds, per fan. Times are given by the test. */
class ChatRateLimiterTest {

    @Test
    void fiveAreAllowedTheSixthIsRefused() {
        ChatRateLimiter limiter = new ChatRateLimiter();
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.tryAcquire(1L, i * 1000L));   // at 0s, 1s, 2s, 3s, 4s
        }
        assertFalse(limiter.tryAcquire(1L, 5000));          // 6th at 5s
    }

    @Test
    void afterTenSecondsTheOldestNoLongerCounts() {
        ChatRateLimiter limiter = new ChatRateLimiter();
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire(1L, i * 1000L);
        }
        assertFalse(limiter.tryAcquire(1L, 9999));          // the 0s message is still inside the window
        assertTrue(limiter.tryAcquire(1L, 10_000));         // now it is 10 s old: one slot free
    }

    @Test
    void eachFanHasTheirOwnLimit() {
        ChatRateLimiter limiter = new ChatRateLimiter();
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire(1L, 0);
        }
        assertFalse(limiter.tryAcquire(1L, 0));
        assertTrue(limiter.tryAcquire(2L, 0));              // another fan is not affected
    }
}
