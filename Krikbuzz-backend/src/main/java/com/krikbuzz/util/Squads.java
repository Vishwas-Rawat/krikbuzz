package com.krikbuzz.util;

import java.util.List;

/**
 * Players for the simulated demo match: India vs Australia. 11 per team, in batting order.
 * The match itself is simulated (random balls), it is not a real game.
 */
public final class Squads {

    private Squads() {
    }

    /** India (bats in innings 1). The last 5 are the bowlers. */
    public static final List<String> TEAM_A = List.of(
            "Rohit Sharma", "Shubman Gill", "Virat Kohli", "Shreyas Iyer", "KL Rahul", "Hardik Pandya",
            "Ravindra Jadeja", "Axar Patel", "Kuldeep Yadav", "Jasprit Bumrah", "Mohammed Siraj");

    /** Australia (bats in innings 2). The last 5 are the bowlers. */
    public static final List<String> TEAM_B = List.of(
            "Travis Head", "Mitchell Marsh", "Steve Smith", "Marnus Labuschagne", "Glenn Maxwell", "Alex Carey",
            "Pat Cummins", "Mitchell Starc", "Josh Hazlewood", "Adam Zampa", "Nathan Lyon");

    /** Who bats in this innings. */
    public static List<String> battingSide(int innings) {
        if (innings == 1) {
            return TEAM_A;
        }
        return TEAM_B;
    }

    /** Who bowls this over: the other team's last 5 players take turns, one over each. */
    public static String bowler(int innings, int over) {
        List<String> fielding = TEAM_B;
        if (innings == 2) {
            fielding = TEAM_A;
        }
        List<String> bowlers = fielding.subList(6, 11);  // players 7 to 11
        return bowlers.get((over - 1) % bowlers.size());
    }
}
