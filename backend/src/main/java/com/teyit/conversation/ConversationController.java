package com.teyit.conversation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teyit.audit.AuditEvent;
import com.teyit.audit.AuditEventType;
import com.teyit.audit.AuditLog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/conversations")
class ConversationController {

    private final ConversationService service;
    private final AuditLog audit;
    private final ObjectMapper json;

    ConversationController(ConversationService service, AuditLog audit, ObjectMapper json) {
        this.service = service;
        this.audit = audit;
        this.json = json;
    }

    record StartRequest(@NotNull Long accountId) {
    }

    record MessageRequest(@NotBlank @Size(max = 2_000) String text) {
    }

    record AuditEventView(AuditEventType type, Instant createdAt, JsonNode payload) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ConversationService.Started start(@Valid @RequestBody StartRequest request) {
        return service.start(request.accountId());
    }

    @PostMapping("/{id}/messages")
    ConversationService.Reply send(@PathVariable UUID id, @Valid @RequestBody MessageRequest request) {
        return service.handle(id, request.text());
    }

    /** Denetim paneli için: konuşmadaki her adım, engellenen taslaklar dahil. */
    @GetMapping("/{id}/audit")
    List<AuditEventView> audit(@PathVariable UUID id) {
        List<AuditEvent> events = audit.forConversation(id);
        if (events.isEmpty()) {
            throw new NotFoundException("Konuşma bulunamadı: " + id);
        }
        return events.stream()
                .map(e -> new AuditEventView(e.getType(), e.getCreatedAt(), parse(e.getPayload())))
                .toList();
    }

    private JsonNode parse(String payload) {
        try {
            return json.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Denetim kaydı okunamadı", e);
        }
    }
}
