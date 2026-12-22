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

/** One row of the "commentary" table: the one-line commentary for one ball. */
@Entity
@Table(name = "commentary")
public class Commentary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Which ball this line is for (balls.id). Plain id, same idea as Ball.matchId. */
    @Column(name = "ball_id", nullable = false, unique = true)
    private Long ballId;

    @Column(nullable = false, length = 300)
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CommentarySource source;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Commentary() {
    }

    public Commentary(Long ballId, String text, CommentarySource source) {
        this.ballId = ballId;
        this.text = text;
        this.source = source;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getBallId() { return ballId; }
    public String getText() { return text; }
    public CommentarySource getSource() { return source; }
    public Instant getCreatedAt() { return createdAt; }
}
