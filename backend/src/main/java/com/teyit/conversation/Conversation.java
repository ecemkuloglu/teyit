package com.teyit.conversation;

import com.teyit.identity.IdentityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** Bir müşteriyle yürütülen konuşma; tek bir borç kaydına bağlıdır. */
@Entity
public class Conversation {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private Long accountId;

    @Column(nullable = false, updatable = false)
    private Instant startedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IdentityStatus identityStatus;

    @Column(nullable = false)
    private int failedIdentityAttempts;

    /** Temsilciye devredildiği an; devredilmediyse null. Devirden sonra asistan cevap vermez. */
    private Instant handedOffAt;

    protected Conversation() {
    }

    Conversation(Long accountId, Instant startedAt) {
        this.id = UUID.randomUUID();
        this.accountId = accountId;
        this.startedAt = startedAt;
        this.identityStatus = IdentityStatus.PENDING;
        this.failedIdentityAttempts = 0;
    }

    void updateIdentity(IdentityStatus status, int failedAttempts) {
        this.identityStatus = status;
        this.failedIdentityAttempts = failedAttempts;
    }

    void markHandedOff(Instant at) {
        this.handedOffAt = at;
    }

    public boolean isHandedOff() {
        return handedOffAt != null;
    }

    public UUID getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public IdentityStatus getIdentityStatus() {
        return identityStatus;
    }

    public int getFailedIdentityAttempts() {
        return failedIdentityAttempts;
    }
}
