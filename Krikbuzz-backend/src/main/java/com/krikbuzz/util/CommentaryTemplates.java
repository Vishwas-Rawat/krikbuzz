package com.krikbuzz.util;

import com.krikbuzz.dto.BallDto;

/**
 * Ready-made commentary lines, used when the AI is off, busy, out of budget, or wrote a number
 * that isn't in the ball data. Built only from the ball, so they can never be wrong.
 * Several versions per kind; the ball's seq picks one, so the feed doesn't repeat itself.
 * {b} = batter, {w} = bowler, {r} = "1 run" / "2 runs".
 */
public final class CommentaryTemplates {

    private static final String[] WICKET = {
            "OUT! {w} gets {b}.",
            "Wicket! {b} has to walk back, {w} strikes.",
            "Gone! {w} breaks through and {b} is out.",
            "That's the end of {b}. Big moment for {w}.",
            "{w} celebrates, {b} is on the way back."
    };
    private static final String[] SIX = {
            "SIX! {b} sends {w} over the rope.",
            "Huge hit! {b} clears the boundary for SIX.",
            "Into the stands! {b} takes {w} for six.",
            "{b} goes big and it sails all the way. SIX."
    };
    private static final String[] FOUR = {
            "FOUR! {b} finds the gap off {w}.",
            "{b} drives it to the fence. FOUR.",
            "Races away to the boundary, lovely shot from {b}.",
            "{b} times it well and it runs away for four."
    };
    private static final String[] DOT = {
            "Dot ball. {w} keeps {b} quiet.",
            "Good ball from {w}, no run.",
            "{b} defends solidly, nothing taken.",
            "Beaten! {w} goes past the edge of {b}.",
            "Tight line from {w}, {b} can't get it away."
    };
    private static final String[] RUNS = {
            "{b} takes {r} off {w}.",
            "Pushed into the gap, {b} picks up {r}.",
            "{b} works it away and they run {r}.",
            "Quick running from {b}, {r} added.",
            "{w} bowls, {b} turns it around for {r}."
    };
    private static final String[] WIDE = {
            "Wide from {w}, {r} added.",
            "Wayward from {w}. Wide, {r}.",
            "{w} strays wide, {r} to the total."
    };
    private static final String[] NO_BALL = {
            "No-ball from {w}, {r} added.",
            "{w} oversteps. No-ball, {r}.",
            "Free runs: no-ball from {w}, {r}."
    };

    private CommentaryTemplates() {
    }

    public static String lineFor(BallDto ball) {
        String[] options;
        if (ball.wicket()) {
            options = WICKET;
        } else if ("wd".equals(ball.extra())) {
            options = WIDE;
        } else if ("nb".equals(ball.extra())) {
            options = NO_BALL;
        } else if (ball.runs() == 6) {
            options = SIX;
        } else if (ball.runs() == 4) {
            options = FOUR;
        } else if (ball.runs() == 0) {
            options = DOT;
        } else {
            options = RUNS;
        }
        // seq 41 with 5 options → 41 % 5 = 1 → the 2nd line. The next ball gets a different one.
        String template = options[(int) (ball.seq() % options.length)];
        return template.replace("{b}", ball.batter())
                .replace("{w}", ball.bowler())
                .replace("{r}", runs(ball.runs()));
    }

    /** 1 -> "1 run", 2 -> "2 runs" */
    private static String runs(int n) {
        return n + (n == 1 ? " run" : " runs");
    }
}
