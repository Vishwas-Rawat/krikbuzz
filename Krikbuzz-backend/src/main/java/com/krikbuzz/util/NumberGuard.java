package com.krikbuzz.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Our guard against the AI inventing stats (rule M6): every number in the AI's text must
 * also be in the data we gave it. One unknown number → we throw the AI's text away.
 *
 * Example: facts say "Rohit Sharma 23 runs". AI answers "Rohit has 23 runs" → OK.
 * AI answers "Rohit has 25 runs" → 25 is not in the facts → rejected.
 */
public final class NumberGuard {

    /** 23, 4.2, 8.00 ... */
    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private NumberGuard() {
    }

    /** Every number written in the text, in order. "45/3 in 5.0 overs" → [45, 3, 5.0] */
    public static List<String> numbersIn(String text) {
        List<String> numbers = new ArrayList<>();
        Matcher m = NUMBER.matcher(text);
        while (m.find()) {
            numbers.add(m.group());
        }
        return numbers;
    }

    /**
     * true if each number in aiText is also somewhere in allowedText.
     * Compared as values, so "8" matches "8.00" and "5.0" matches "5".
     */
    public static boolean onlyKnownNumbers(String aiText, String allowedText) {
        List<BigDecimal> allowed = new ArrayList<>();
        for (String n : numbersIn(allowedText)) {
            allowed.add(new BigDecimal(n));
        }
        for (String n : numbersIn(aiText)) {
            BigDecimal value = new BigDecimal(n);
            boolean found = false;
            for (BigDecimal a : allowed) {
                if (a.compareTo(value) == 0) {   // compareTo: 8.00 equals 8 (equals() would say no)
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }
}
