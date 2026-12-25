package com.krikbuzz.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BadWordsTest {

    @Test
    void findsAbuseInAnyCase() {
        assertTrue(BadWords.contains("You are a FUCKING idiot"));
        assertTrue(BadWords.contains("abe chutiya!!"));
    }

    @Test
    void spacesAndSymbolsDontHideIt() {
        assertTrue(BadWords.contains("chu tiya"));
        assertTrue(BadWords.contains("chutiy a"));
        assertTrue(BadWords.contains("c.h.u.t.i.y.a"));
    }

    @Test
    void normalWordsWithAPieceInsideAreFine() {
        assertFalse(BadWords.contains("What a grandiose shot"));   // "randi" is inside, but not checked joined
    }

    @Test
    void normalCricketTalkIsFine() {
        assertFalse(BadWords.contains("What a six! Kohli is on fire"));
        assertFalse(BadWords.contains("This bowler is useless today"));
    }

    @Test
    void onlyWholeWordsCount() {
        assertFalse(BadWords.contains("Scunthorpe is a town"));   // "cunt" is inside a word, not a word
    }
}
