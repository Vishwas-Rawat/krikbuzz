package com.krikbuzz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row of the "chat_messages" table: a message a fan sent in a match's chat. */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Plain ids (not @ManyToOne), same idea as Prediction. */
    @Column(name = "match_id", nullable = false, length = 50)
    private String matchId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** The column is "message": "text" is also a SQL type name, so we avoid it. */
    @Column(name = "message", nullable = false, length = 300)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ChatMessage() {
    }

    public ChatMessage(String matchId, Long userId, String text) {
        this.matchId = matchId;
        this.userId = userId;
        this.text = text;
    }

    /** Runs just before the first save: sets the time. */
    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public Long getUserId() { return userId; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
