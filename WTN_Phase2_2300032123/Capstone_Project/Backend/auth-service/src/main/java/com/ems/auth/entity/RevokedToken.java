package com.ems.auth.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "revoked_tokens", indexes = {
        @Index(name = "idx_revoked_token", columnList = "token_hash", unique = true)
})
public class RevokedToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime revokedAt;

    @PrePersist
    protected void onCreate() {
        revokedAt = LocalDateTime.now();
    }

    public RevokedToken() {}
    public RevokedToken(String tokenHash) { this.tokenHash = tokenHash; }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public LocalDateTime getRevokedAt() { return revokedAt; }
}
