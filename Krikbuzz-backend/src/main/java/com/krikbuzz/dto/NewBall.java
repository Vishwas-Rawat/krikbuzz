package com.krikbuzz.dto;

import com.krikbuzz.entity.ExtraType;

/**
 * What happened on a ball, before it gets a seq. The simulator will create these.
 * extra = null for a normal ball.
 */
public record NewBall(
        int innings,
        int over,
        int runs,
        ExtraType extra,
        boolean wicket,
        String batter,
        String bowler
) {
}
