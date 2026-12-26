package com.krikbuzz.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The "never invent a number" guard (rule M6). */
class NumberGuardTest {

    private static final String FACTS = "India 45/3 in 5.0 overs, run rate 9.00. Rohit Sharma 23 runs.";

    @Test
    void findsAllNumbers() {
        assertEquals(List.of("45", "3", "5.0", "9.00", "23"), NumberGuard.numbersIn(FACTS));
    }

    @Test
    void numbersFromTheFactsAreAllowed() {
        assertTrue(NumberGuard.onlyKnownNumbers("Rohit Sharma is top scorer with 23 runs.", FACTS));
        assertTrue(NumberGuard.onlyKnownNumbers("The run rate is 9 and they are 45 for 3.", FACTS)); // 9 = 9.00
        assertTrue(NumberGuard.onlyKnownNumbers("Rohit is batting well.", FACTS));                    // no numbers
    }

    @Test
    void anInventedNumberIsCaught() {
        assertFalse(NumberGuard.onlyKnownNumbers("Rohit has 25 runs.", FACTS));
        assertFalse(NumberGuard.onlyKnownNumbers("India will make 180.", FACTS));
    }
}
