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

/** One row of the "users" table. */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(unique = true, length = 20)
    private String nickname;

    @Column(length = 30)
    private String avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** JPA needs an empty constructor. */
    protected User() {
    }

    public User(String email, String passwordHash, String name, String nickname, String avatar, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.nickname = nickname;
        this.avatar = avatar;
        this.role = role;
    }

    /** Runs just before the first save: sets the sign-up time. */
    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getName() { return name; }
    public String getNickname() { return nickname; }
    public String getAvatar() { return avatar; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }

    /** The name other fans see: nickname if set, else the real name. */
    public String getDisplayName() {
        return (nickname != null && !nickname.isBlank()) ? nickname : name;
    }
}
