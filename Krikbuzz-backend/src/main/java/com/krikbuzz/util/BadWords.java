package com.krikbuzz.util;

import java.util.List;
import java.util.Set;

/**
 * A small list of abusive words (English and Hindi). Checked BEFORE the AI: it is instant and
 * free, and it still works if the AI is down. The AI catches what a word list can't
 * (threats, hate, insults written in a clever way).
 */
public final class BadWords {

    private static final Set<String> WORDS = Set.of(
            "fuck", "fucking", "fucker", "motherfucker", "shit", "bitch", "bastard", "asshole",
            "dick", "cunt", "slut", "whore",
            "chutiya", "chutiye", "madarchod", "behenchod", "bhenchod", "bhosdike", "bsdk",
            "gandu", "randi", "lund", "lavda", "lauda", "harami"
    );

    /**
     * Long words that are also checked with all spaces and symbols removed, so "chu tiya" or
     * "c.h.u.t.i.y.a" are still caught. Only words that are never part of a normal word
     * (not "randi": it is inside "grandiose").
     */
    private static final List<String> JOINED = List.of(
            "fuck", "motherfucker", "asshole", "bitch",
            "chutiya", "chutiye", "madarchod", "behenchod", "bhenchod", "bhosdike"
    );

    private BadWords() {
    }

    /**
     * Two checks:
     * 1. Word by word: "You are a FUCKING idiot" → you, are, a, fucking, idiot → "fucking" is in the list.
     * 2. Joined: "chu tiya!!" → letters only → "chutiya" → contains a JOINED word.
     */
    public static boolean contains(String text) {
        String lower = text.toLowerCase();
        for (String word : lower.split("[^a-z]+")) {
            if (WORDS.contains(word)) {
                return true;
            }
        }
        String joined = lower.replaceAll("[^a-z]", "");
        for (String bad : JOINED) {
            if (joined.contains(bad)) {
                return true;
            }
        }
        return false;
    }
}
