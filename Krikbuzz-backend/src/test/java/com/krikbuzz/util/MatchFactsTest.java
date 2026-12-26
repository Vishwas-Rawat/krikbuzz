package com.krikbuzz.util;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The facts "Ask the match" sends to the AI must match the stored balls exactly. */
class MatchFactsTest {

    private Ball ball(long seq, int innings, int runs, ExtraType extra, boolean wicket, String batter, String bowler) {
        return new Ball("demo", seq, 1, innings, 1, runs, extra, wicket, batter, bowler);
    }

    @Test
    void countsBattersBowlersAndExtras() {
        List<Ball> balls = List.of(
                ball(1, 1, 4, null, false, "Rohit Sharma", "Pat Cummins"),
                ball(2, 1, 6, null, false, "Rohit Sharma", "Pat Cummins"),
                ball(3, 1, 1, ExtraType.WD, false, "Rohit Sharma", "Pat Cummins"),
                ball(4, 1, 0, null, true, "Shubman Gill", "Pat Cummins"),
                ball(5, 1, 2, null, false, "Virat Kohli", "Pat Cummins"));

        MatchFacts.Facts f = MatchFacts.build(balls, "India", "Australia", 5, 1, null);

        assertTrue(f.text().contains("India batting: 13/1 in 0.4 overs"));           // 4+6+1+0+2, wide not a ball
        assertTrue(f.text().contains("extras 1"));
        assertTrue(f.text().contains("Rohit Sharma 10 runs off 2 balls (1 fours, 1 sixes), not out"));
        assertTrue(f.text().contains("Shubman Gill 0 runs off 1 balls (0 fours, 0 sixes), out"));
        assertTrue(f.text().contains("Pat Cummins 1 wickets for 13 runs"));
        assertEquals("Top scorer this game: Rohit Sharma, 10 runs.", f.topScorerLine());
    }

    @Test
    void secondInningsShowsTargetAndWhatIsNeeded() {
        List<Ball> balls = List.of(
                ball(1, 1, 6, null, false, "Rohit Sharma", "Pat Cummins"),
                ball(2, 2, 4, null, false, "Travis Head", "Jasprit Bumrah"));

        MatchFacts.Facts f = MatchFacts.build(balls, "India", "Australia", 1, 1, "India won by 3 runs");

        assertTrue(f.text().contains("Target 7. Need 3 from 5 balls."));
        assertTrue(f.text().contains("Previous game: India won by 3 runs."));
    }

    @Test
    void noBallsYet() {
        MatchFacts.Facts f = MatchFacts.build(List.of(), "India", "Australia", 5, 3, null);
        assertTrue(f.text().contains("No ball has been bowled yet"));
    }
}
