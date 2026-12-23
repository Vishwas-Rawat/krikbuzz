package com.krikbuzz.util;

import com.krikbuzz.entity.Ball;

import java.util.List;

/**
 * Looks at the balls of the current game and works out where the next ball goes:
 * which innings, which over, who is batting, or that a new game must start.
 *
 * Pure logic (no database), so it is easy to test. Because it is worked out from the
 * saved balls every time, the simulator carries on correctly after an app restart.
 */
public final class GameState {

    /** All out = 10 wickets. */
    static final int MAX_WICKETS = 10;

    private final boolean gameOver;
    private final int innings;
    private final int over;
    private final String striker;

    private GameState(boolean gameOver, int innings, int over, String striker) {
        this.gameOver = gameOver;
        this.innings = innings;
        this.over = over;
        this.striker = striker;
    }

    public boolean isGameOver() { return gameOver; }
    public int getInnings() { return innings; }
    public int getOver() { return over; }
    public String getStriker() { return striker; }

    /** A new game starts with innings 1, over 1, the first batter on strike. */
    public static GameState newGame() {
        return new GameState(false, 1, 1, Squads.battingSide(1).get(0));
    }

    /**
     * @param gameBalls       all balls of the current game, oldest first
     * @param oversPerInnings e.g. 5
     */
    public static GameState next(List<Ball> gameBalls, int oversPerInnings) {
        if (gameBalls.isEmpty()) {
            return newGame();
        }
        int currentInnings = gameBalls.get(gameBalls.size() - 1).getInnings();
        InningsStats first = InningsStats.of(gameBalls, 1);
        InningsStats current = InningsStats.of(gameBalls, currentInnings);

        boolean inningsDone = current.legalBalls >= oversPerInnings * 6
                || current.wickets >= MAX_WICKETS
                || (currentInnings == 2 && current.runs > first.runs);   // target chased

        if (!inningsDone) {
            int over = current.legalBalls / 6 + 1;   // 1-based
            String striker = Squads.battingSide(currentInnings).get(current.strikerIndex);
            return new GameState(false, currentInnings, over, striker);
        }
        if (currentInnings == 1) {
            // Innings 1 is over: innings 2 starts with team B's first batter
            return new GameState(false, 2, 1, Squads.battingSide(2).get(0));
        }
        // Innings 2 is over: this game is finished
        return new GameState(true, 0, 0, null);
    }

    /** Runs, wickets, legal balls and who is on strike, for one innings. */
    static final class InningsStats {
        int runs;
        int wickets;
        int legalBalls;
        int strikerIndex = 0;     // batting order position of the batter facing
        int nonStrikerIndex = 1;  // the other batter
        int nextBatterIndex = 2;  // who comes in at the next wicket

        static InningsStats of(List<Ball> balls, int innings) {
            InningsStats s = new InningsStats();
            for (Ball ball : balls) {
                if (ball.getInnings() != innings) {
                    continue;
                }
                s.runs += ball.getRuns();
                if (ball.isWicket()) {
                    s.wickets++;
                    // the new batter takes the place of the one who is out
                    s.strikerIndex = Math.min(s.nextBatterIndex, 10);
                    s.nextBatterIndex++;
                } else if (ball.isLegal() && ball.getRuns() % 2 == 1) {
                    s.swapEnds();   // 1 or 3 runs: batters change ends
                }
                if (ball.isLegal()) {
                    s.legalBalls++;
                    if (s.legalBalls % 6 == 0) {
                        s.swapEnds();   // end of over: the other batter faces next
                    }
                }
            }
            return s;
        }

        private void swapEnds() {
            int temp = strikerIndex;
            strikerIndex = nonStrikerIndex;
            nonStrikerIndex = temp;
        }
    }
}
