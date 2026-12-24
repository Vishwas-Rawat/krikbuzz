package com.krikbuzz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row of the "predictions" table: a fan's guess for the runs of one over. */
@Entity
@Table(name = "predictions")
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Plain ids (not @ManyToOne), same idea as Ball.matchId. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "match_id", nullable = false, length = 50)
    private String matchId;

    @Column(name = "game_no", nullable = false)
    private int gameNo;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_no", nullable = false)
    private int overNo;

    /** "0-5", "6-10" or "11+" */
    @Column(nullable = false, length = 5)
    private String bucket;

    /** null until the over is finished. Then 10, 3 or 0. */
    private Integer points;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Prediction() {
    }

    public Prediction(Long userId, String matchId, int gameNo, int innings, int overNo, String bucket) {
        this.userId = userId;
        this.matchId = matchId;
        this.gameNo = gameNo;
        this.innings = innings;
        this.overNo = overNo;
        this.bucket = bucket;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    /** The only change ever made to a prediction: its score, once. */
    public void setPoints(int points) {
        this.points = points;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getMatchId() { return matchId; }
    public int getGameNo() { return gameNo; }
    public int getInnings() { return innings; }
    public int getOverNo() { return overNo; }
    public String getBucket() { return bucket; }
    public Integer getPoints() { return points; }
    public Instant getCreatedAt() { return createdAt; }
}
