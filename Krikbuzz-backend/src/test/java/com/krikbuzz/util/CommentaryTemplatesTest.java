package com.krikbuzz.util;

import com.krikbuzz.dto.BallDto;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommentaryTemplatesTest {

    private BallDto ball(long seq, int runs, String extra, boolean wicket) {
        return new BallDto("ball", seq, "demo", 1, 1, 2, runs, extra, wicket, "Rohit Sharma", "Pat Cummins", Instant.now());
    }

    @Test
    void eachKindOfBallGetsTheRightWords() {
        assertTrue(CommentaryTemplates.lineFor(ball(0, 6, null, false)).contains("SIX"));
        assertTrue(CommentaryTemplates.lineFor(ball(0, 4, null, false)).contains("FOUR"));
        assertTrue(CommentaryTemplates.lineFor(ball(0, 0, null, true)).contains("OUT"));
        assertTrue(CommentaryTemplates.lineFor(ball(0, 1, "wd", false)).contains("Wide"));
        assertTrue(CommentaryTemplates.lineFor(ball(0, 2, null, false)).contains("2 runs"));
    }

    @Test
    void theSameKindOfBallGetsDifferentLines() {
        Set<String> lines = new HashSet<>();
        for (long seq = 1; seq <= 5; seq++) {
            lines.add(CommentaryTemplates.lineFor(ball(seq, 0, null, false)));   // 5 dot balls in a row
        }
        assertTrue(lines.size() >= 4);
    }

    @Test
    void namesAreFilledAndNoPlaceholderIsLeft() {
        for (long seq = 0; seq < 6; seq++) {
            String line = CommentaryTemplates.lineFor(ball(seq, 1, null, false));
            assertFalse(line.contains("{"));
        }
    }

    @Test
    void templatesNeverAddANumberThatIsNotInTheBall() {
        for (long seq = 0; seq < 6; seq++) {
            String line = CommentaryTemplates.lineFor(ball(seq, 4, null, false));
            assertTrue(NumberGuard.onlyKnownNumbers(line, "4 runs"));
        }
    }
}
