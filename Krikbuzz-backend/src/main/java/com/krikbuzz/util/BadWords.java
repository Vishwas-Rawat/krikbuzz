package com.krikbuzz.util;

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

    private BadWords() {
    }

    /** "You are a F*cking idiot!!" → words: you, are, a, f, cking, idiot. Any word in the list → true. */
    public static boolean contains(String text) {
        String[] words = text.toLowerCase().split("[^a-z]+");
        for (String word : words) {
            if (WORDS.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
