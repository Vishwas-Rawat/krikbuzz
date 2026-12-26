package com.krikbuzz.service;

import com.krikbuzz.util.MatchFacts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** When the AI is off: common questions are answered from the facts, the rest are refused. */
class AskServiceTest {

    private final MatchFacts.Facts facts = new MatchFacts.Facts("...",
            "India 45/3 in 5.0 overs (innings 1).",
            "Top scorer this game: Rohit Sharma, 23 runs.",
            "Best bowler this game: Pat Cummins, 2 wickets for 10 runs.");

    @Test
    void commonQuestionsAreAnswered() {
        assertEquals(facts.topScorerLine(), AskService.withoutAi("Who is the top scorer?", facts));
        assertEquals(facts.bestBowlerLine(), AskService.withoutAi("Who took most wickets?", facts));
        assertEquals(facts.scoreLine(), AskService.withoutAi("What's the score?", facts));
    }

    @Test
    void anythingElseIsRefused() {
        assertEquals(AskService.CANT_ANSWER, AskService.withoutAi("Who will win the World Cup?", facts));
    }
}
