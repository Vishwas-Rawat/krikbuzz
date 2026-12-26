package com.krikbuzz.util;

import com.krikbuzz.entity.Ball;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turns the stored balls of the current game into plain "facts" text for "Ask the match".
 * The AI only sees this text, so it can only answer from our data (rule M6).
 * Plain Java, no database: easy to test.
 *
 * Example output:
 *   Match: India vs Australia, 5 overs per innings, game 12.
 *   Innings 1, India batting: 45/3 in 5.0 overs, run rate 9.00. Innings finished.
 *   Innings 1 batting: Rohit Sharma 20 runs off 11 balls (2 fours, 1 six), out. ...
 *   Top scorer this game: Rohit Sharma, 20 runs.
 */
public final class MatchFacts {

    /** text = everything for the AI. The other lines are used when the AI is not available. */
    public record Facts(String text, String scoreLine, String topScorerLine, String bestBowlerLine) {
    }

    /** Runs, balls etc. of one batter or bowler. */
    private static final class Player {
        int runs;
        int balls;
        int fours;
        int sixes;
        int wickets;
        boolean out;
    }

    private MatchFacts() {
    }

    public static Facts build(List<Ball> gameBalls, String teamA, String teamB, int oversPerInnings,
                              int gameNo, String previousResult) {
        StringBuilder text = new StringBuilder();
        text.append("Match: ").append(teamA).append(" vs ").append(teamB).append(", ")
                .append(oversPerInnings).append(" overs per innings, game ").append(gameNo).append(".\n");
        text.append("Runs from wides and no-balls are extras: they count for the team, not the batter.\n");

        if (gameBalls.isEmpty()) {
            text.append("No ball has been bowled yet in this game.\n");
            addPrevious(text, previousResult);
            String score = "No ball has been bowled yet in this game.";
            return new Facts(text.toString(), score, score, score);
        }

        String scoreLine = "";
        String topName = null;
        int topRuns = -1;
        String bestName = null;
        int bestWickets = -1;
        int bestRuns = 0;
        int firstInningsRuns = 0;

        for (int innings = 1; innings <= 2; innings++) {
            List<Ball> balls = new ArrayList<>();
            for (Ball b : gameBalls) {
                if (b.getInnings() == innings) {
                    balls.add(b);
                }
            }
            if (balls.isEmpty()) {
                continue;
            }
            String batting = innings == 1 ? teamA : teamB;
            String bowling = innings == 1 ? teamB : teamA;

            int runs = 0;
            int wickets = 0;
            int legal = 0;
            int extras = 0;
            // LinkedHashMap keeps the order players first appeared (batting order)
            Map<String, Player> batters = new LinkedHashMap<>();
            Map<String, Player> bowlers = new LinkedHashMap<>();
            for (Ball b : balls) {
                Player batter = batters.computeIfAbsent(b.getBatter(), k -> new Player());
                Player bowler = bowlers.computeIfAbsent(b.getBowler(), k -> new Player());
                runs += b.getRuns();
                bowler.runs += b.getRuns();
                if (b.isLegal()) {
                    legal++;
                    batter.balls++;
                    bowler.balls++;
                    batter.runs += b.getRuns();
                    if (b.getRuns() == 4) batter.fours++;
                    if (b.getRuns() == 6) batter.sixes++;
                } else {
                    extras += b.getRuns();
                }
                if (b.isWicket()) {
                    wickets++;
                    batter.out = true;
                    bowler.wickets++;
                }
            }
            if (innings == 1) {
                firstInningsRuns = runs;
            }

            String overs = (legal / 6) + "." + (legal % 6);
            String rate = legal == 0 ? "0.00" : String.format(Locale.ROOT, "%.2f", runs * 6.0 / legal);
            boolean done = legal >= oversPerInnings * 6 || wickets >= 10
                    || (innings == 2 && runs > firstInningsRuns);

            text.append("Innings ").append(innings).append(", ").append(batting).append(" batting: ")
                    .append(runs).append("/").append(wickets).append(" in ").append(overs)
                    .append(" overs, run rate ").append(rate).append(", extras ").append(extras).append(".");
            if (innings == 2) {
                int target = firstInningsRuns + 1;
                text.append(" Target ").append(target).append(".");
                if (!done) {
                    int need = target - runs;
                    int ballsLeft = oversPerInnings * 6 - legal;
                    text.append(" Need ").append(need).append(" from ").append(ballsLeft).append(" balls.");
                }
            }
            text.append(done ? " Innings finished.\n" : " Innings in progress.\n");
            scoreLine = batting + " " + runs + "/" + wickets + " in " + overs + " overs (innings " + innings + ").";

            text.append("Innings ").append(innings).append(" batting (").append(batting).append("): ");
            for (Map.Entry<String, Player> e : batters.entrySet()) {
                Player p = e.getValue();
                text.append(e.getKey()).append(" ").append(p.runs).append(" runs off ").append(p.balls)
                        .append(" balls (").append(p.fours).append(" fours, ").append(p.sixes).append(" sixes)")
                        .append(p.out ? ", out" : ", not out").append("; ");
                if (p.runs > topRuns) {
                    topRuns = p.runs;
                    topName = e.getKey();
                }
            }
            text.append("\n");

            text.append("Innings ").append(innings).append(" bowling (").append(bowling).append("): ");
            for (Map.Entry<String, Player> e : bowlers.entrySet()) {
                Player p = e.getValue();
                text.append(e.getKey()).append(" ").append(p.wickets).append(" wickets for ").append(p.runs)
                        .append(" runs in ").append(p.balls / 6).append(".").append(p.balls % 6).append(" overs; ");
                // Best bowler: most wickets; if equal, fewer runs given
                if (p.wickets > bestWickets || (p.wickets == bestWickets && p.runs < bestRuns)) {
                    bestWickets = p.wickets;
                    bestRuns = p.runs;
                    bestName = e.getKey();
                }
            }
            text.append("\n");
        }

        // The last 6 balls, newest last
        text.append("Last balls: ");
        for (int i = Math.max(0, gameBalls.size() - 6); i < gameBalls.size(); i++) {
            Ball b = gameBalls.get(i);
            text.append("innings ").append(b.getInnings()).append(" over ").append(b.getOverNo()).append(" ")
                    .append(b.getBowler()).append(" to ").append(b.getBatter()).append(": ")
                    .append(describe(b)).append("; ");
        }
        text.append("\n");

        String top = "Top scorer this game: " + topName + ", " + topRuns + " runs.";
        String best = "Best bowler this game: " + bestName + ", " + bestWickets + " wickets for " + bestRuns + " runs.";
        text.append(top).append("\n").append(best).append("\n");
        addPrevious(text, previousResult);
        return new Facts(text.toString(), scoreLine, top, best);
    }

    private static void addPrevious(StringBuilder text, String previousResult) {
        if (previousResult != null) {
            text.append("Previous game: ").append(previousResult).append(".\n");
        }
    }

    /** One ball in words: "4 runs", "wide, 1 run", "wicket" */
    private static String describe(Ball b) {
        String s = b.getRuns() + (b.getRuns() == 1 ? " run" : " runs");
        if (b.getExtraType() != null) {
            s = b.getExtraType().name().equals("WD") ? "wide, " + s : "no-ball, " + s;
        }
        if (b.isWicket()) {
            s = s + ", wicket";
        }
        return s;
    }
}
