package com.teyit.conversation;

import com.teyit.llm.LlmMessage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Konuşmadaki bir mesaj. Asistan mesajı, müşteriye gerçekten gönderilen metindir;
 * engellenen taslaklar burada değil, denetim kaydında durur.
 */
@Entity
@Table(indexes = @Index(columnList = "conversationId"))
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private UUID conversationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private LlmMessage.Role role;

    @Column(nullable = false, updatable = false, length = 4_000)
    private String text;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected ChatMessage() {
    }

    ChatMessage(UUID conversationId, LlmMessage.Role role, String text, Instant createdAt) {
        this.conversationId = conversationId;
        this.role = role;
        this.text = text;
        this.createdAt = createdAt;
    }

    LlmMessage.Role getRole() {
        return role;
    }

    String getText() {
        return text;
    }

    LlmMessage toLlmMessage() {
        return new LlmMessage(role, text);
    }
}
