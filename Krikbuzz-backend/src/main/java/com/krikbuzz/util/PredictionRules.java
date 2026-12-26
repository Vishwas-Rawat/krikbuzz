package com.krikbuzz.util;

import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;

import java.util.List;

/**
 * The rules of the prediction game (rule M4). Pure logic, no database, easy to test.
 * The frontend has the same rules in utils/score.js.
 */
public final class PredictionRules {

    public static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");
    static final int MAX_WICKETS = 10;

    /**
     * Which over fans can guess right now.
     * nextGame = true: this game is over (or in its last over), so the guess is for over 1 of the NEXT game.
     */
    public record Slot(int innings, int over, boolean nextGame) {
        public Slot(int innings, int over) {
            this(innings, over, false);
        }
    }

    /** Over 1 of the game that starts after this one. */
    static final Slot NEXT_GAME_FIRST_OVER = new Slot(1, 1, true);

    private PredictionRules() {
    }

    public static boolean isValidBucket(String bucket) {
        return BUCKETS.contains(bucket);
    }

    /** 4 runs -> "0-5", 8 -> "6-10", 14 -> "11+" */
    public static String bucketFor(int runs) {
        if (runs <= 5) {
            return "0-5";
        }
        if (runs <= 10) {
            return "6-10";
        }
        return "11+";
    }

    /** Right bucket = 10, the bucket next to it = 3, otherwise 0. */
    public static int points(String guess, String actual) {
        int distance = Math.abs(BUCKETS.indexOf(guess) - BUCKETS.indexOf(actual));
        if (distance == 0) {
            return 10;
        }
        if (distance == 1) {
            return 3;
        }
        return 0;
    }

    /**
     * During innings 2, fans can ALSO guess over 1 of the next game, any time.
     * The game can end early (target reached, all out), and the next game starts 2.5 s later,
     * so this gives fans the whole innings to guess it. The balls never pause.
     * In innings 2, "innings 1, over 1" can only mean the next game: this game's is long over.
     */
    public static boolean isNextGameFirstOver(ScoreboardDto score, int innings, int over) {
        return score.innings() == 2 && innings == 1 && over == 1;
    }

    /**
     * The next over that has NOT started yet.
     * Example: 5 overs, innings 1, 14 legal balls (over 3 is going on) -> innings 1, over 4.
     * When this game is finished (or in its last over), it's over 1 of the next game, because the
     * next game's first ball comes 2.5 s after this game's last one: without this, fans could never
     * guess over 1 of any game after the first.
     *
     * @param score    the score of the innings being played now (ScoreCalculator.score)
     * @param lastBall the newest ball of this game, or null if none yet
     */
    public static Slot openOver(ScoreboardDto score, Ball lastBall, int oversPerInnings) {
        int innings = score.innings();
        boolean inningsDone = score.legalBalls() >= oversPerInnings * 6
                || score.wickets() >= MAX_WICKETS
                || (score.target() != null && score.runs() >= score.target());
        if (inningsDone) {
            return innings == 1 ? new Slot(2, 1) : NEXT_GAME_FIRST_OVER;
        }

        int over = score.legalBalls() / 6 + 1;   // the over the next legal ball belongs to
        // That over has started if a legal ball of it was bowled, or a wide / no-ball was
        boolean started = score.legalBalls() % 6 != 0
                || (lastBall != null && lastBall.getInnings() == innings && lastBall.getOverNo() == over);
        if (!started) {
            return new Slot(innings, over);
        }
        if (over < oversPerInnings) {
            return new Slot(innings, over + 1);
        }
        return innings == 1 ? new Slot(2, 1) : NEXT_GAME_FIRST_OVER;   // last over is going on
    }
}
