package com.teyit.handoff;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HandoffController {

    private final HandoffService service;
    private final ObjectMapper json;

    HandoffController(HandoffService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    record HandoffView(Long id, UUID conversationId, HandoffReason reason, Instant createdAt, JsonNode summary) {
    }

    /** Temsilci kuyruğu: devredilen konuşmalar ve özetleri. */
    @GetMapping("/handoffs")
    List<HandoffView> queue() {
        return service.queue().stream()
                .map(h -> new HandoffView(h.getId(), h.getConversationId(), h.getReason(), h.getCreatedAt(),
                        parse(h.getSummary())))
                .toList();
    }

    private JsonNode parse(String summary) {
        try {
            return json.readTree(summary);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Devir özeti okunamadı", e);
        }
    }
}
