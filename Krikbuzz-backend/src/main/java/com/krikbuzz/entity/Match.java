package com.krikbuzz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row of the "matches" table. The score is not here: it comes from the balls. */
@Entity
@Table(name = "matches")
public class Match {

    /** We choose the id ourselves (e.g. "demo"), so no @GeneratedValue. */
    @Id
    @Column(length = 50)
    private String id;

    @Column(name = "team_a", nullable = false, length = 50)
    private String teamA;

    @Column(name = "team_b", nullable = false, length = 50)
    private String teamB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MatchStatus status;

    @Column(name = "overs_per_innings", nullable = false)
    private int oversPerInnings;

    @Column(name = "current_game_no", nullable = false)
    private int currentGameNo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** JPA needs an empty constructor. */
    protected Match() {
    }

    public Match(String id, String teamA, String teamB, int oversPerInnings) {
        this.id = id;
        this.teamA = teamA;
        this.teamB = teamB;
        this.oversPerInnings = oversPerInnings;
        this.status = MatchStatus.LIVE;
        this.currentGameNo = 1;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    /** The demo match loops: when a game ends, the next one starts. Used by the simulator later. */
    public void startNextGame() {
        this.currentGameNo += 1;
    }

    public String getId() { return id; }
    public String getTeamA() { return teamA; }
    public String getTeamB() { return teamB; }
    public MatchStatus getStatus() { return status; }
    public int getOversPerInnings() { return oversPerInnings; }
    public int getCurrentGameNo() { return currentGameNo; }
    public Instant getCreatedAt() { return createdAt; }
}
