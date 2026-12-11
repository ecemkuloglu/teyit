package com.teyit.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Konuşmadaki her adımı sırasıyla kaydeder: kim, neye bakarak, ne söyledi. */
@Service
public class AuditLog {

    private final AuditEventRepository events;
    private final ObjectMapper json;
    private final Clock clock;

    public AuditLog(AuditEventRepository events, ObjectMapper json, Clock clock) {
        this.events = events;
        this.json = json;
        this.clock = clock;
    }

    public void record(UUID conversationId, AuditEventType type, Object payload) {
        String body;
        try {
            body = json.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Denetim kaydı JSON'a çevrilemedi: " + type, e);
        }
        events.save(new AuditEvent(conversationId, type, body, clock.instant()));
    }

    public List<AuditEvent> forConversation(UUID conversationId) {
        return events.findByConversationIdOrderByIdAsc(conversationId);
    }
}
