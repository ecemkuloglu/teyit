package com.teyit.handoff;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** Temsilci kuyruğundaki bir devir. Konuşma başına en fazla bir tane olur. */
@Entity
public class Handoff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID conversationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private HandoffReason reason;

    /** {@link HandoffSummary}, JSON olarak. */
    @Column(nullable = false, updatable = false, length = 20_000)
    private String summary;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Handoff() {
    }

    Handoff(UUID conversationId, HandoffReason reason, String summary, Instant createdAt) {
        this.conversationId = conversationId;
        this.reason = reason;
        this.summary = summary;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public HandoffReason getReason() {
        return reason;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
