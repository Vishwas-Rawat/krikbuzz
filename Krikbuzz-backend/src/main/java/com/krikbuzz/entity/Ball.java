package com.krikbuzz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row of the "balls" table = one delivery. Only added, never changed (no setters). */
@Entity
@Table(name = "balls")
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Kept as a plain id (not a @ManyToOne) so loading balls never loads the match too. */
    @Column(name = "match_id", nullable = false, length = 50)
    private String matchId;

    /** Ball number in this match: 1, 2, 3... never resets. Replay ("since") uses it. */
    @Column(nullable = false)
    private long seq;

    @Column(name = "game_no", nullable = false)
    private int gameNo;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_no", nullable = false)
    private int overNo;

    @Column(nullable = false)
    private int runs;

    /** null = a normal legal ball. */
    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", length = 2)
    private ExtraType extraType;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket;

    @Column(nullable = false, length = 50)
    private String batter;

    @Column(nullable = false, length = 50)
    private String bowler;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Ball() {
    }

    public Ball(String matchId, long seq, int gameNo, int innings, int overNo, int runs,
                ExtraType extraType, boolean wicket, String batter, String bowler) {
        this.matchId = matchId;
        this.seq = seq;
        this.gameNo = gameNo;
        this.innings = innings;
        this.overNo = overNo;
        this.runs = runs;
        this.extraType = extraType;
        this.wicket = wicket;
        this.batter = batter;
        this.bowler = bowler;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    /** Wides and no-balls are not legal: they don't count as one of the 6 balls of an over. */
    public boolean isLegal() {
        return extraType == null;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public long getSeq() { return seq; }
    public int getGameNo() { return gameNo; }
    public int getInnings() { return innings; }
    public int getOverNo() { return overNo; }
    public int getRuns() { return runs; }
    public ExtraType getExtraType() { return extraType; }
    public boolean isWicket() { return wicket; }
    public String getBatter() { return batter; }
    public String getBowler() { return bowler; }
    public Instant getCreatedAt() { return createdAt; }
}
