package com.krikbuzz.component;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * How many AI commentary lines we may ask for. A ball comes every ~2.5 s (24 a minute, all day),
 * but the free AI plan allows far fewer calls. When the budget is used up, the ready-made
 * template line is used instead, so the feed never stops.
 *
 * Two simple counters: one for the current minute, one for the current day. Each resets when
 * its minute / day is over.
 */
@Component
public class AiBudget {

    private final int perMinute;
    private final int perDay;

    private long minuteStart = 0;
    private int usedThisMinute = 0;
    private long dayStart = 0;
    private int usedToday = 0;

    public AiBudget(@Value("${app.ai.commentary-per-minute:12}") int perMinute,
                    @Value("${app.ai.commentary-per-day:600}") int perDay) {
        this.perMinute = perMinute;
        this.perDay = perDay;
    }

    /** true = one AI call is allowed now (and counted). synchronized: two threads can't both take the last one. */
    public synchronized boolean tryUse(long nowMs) {
        if (nowMs - minuteStart >= 60_000) {
            minuteStart = nowMs;
            usedThisMinute = 0;
        }
        if (nowMs - dayStart >= 86_400_000) {
            dayStart = nowMs;
            usedToday = 0;
        }
        if (usedThisMinute >= perMinute || usedToday >= perDay) {
            return false;
        }
        usedThisMinute++;
        usedToday++;
        return true;
    }
}
