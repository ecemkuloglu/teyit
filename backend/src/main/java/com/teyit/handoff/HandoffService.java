package com.teyit.handoff;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Konuşmayı temsilci kuyruğuna ekler. */
@Service
public class HandoffService {

    public static final String HANDOFF_REPLY = "Sizi bir müşteri temsilcimize aktarıyorum. Temsilcimiz görüşmemizin "
            + "özetini görecek, bilgilerinizi tekrar anlatmanıza gerek kalmayacak.";

    public static final String VULNERABILITY_REPLY = "Bunu duyduğuma çok üzüldüm. Sizi bir müşteri temsilcimize "
            + "aktarıyorum; durumunuzu dikkate alarak sizinle ilgilenecek.";

    public static final String WAITING_REPLY = "Görüşmeniz müşteri temsilcimize aktarıldı. "
            + "Temsilcimiz en kısa sürede sizinle ilgilenecek.";

    private final HandoffRepository handoffs;
    private final ObjectMapper json;
    private final Clock clock;

    public HandoffService(HandoffRepository handoffs, ObjectMapper json, Clock clock) {
        this.handoffs = handoffs;
        this.json = json;
        this.clock = clock;
    }

    /** Devri kaydeder ve müşteriye gidecek sabit cevabı döner. */
    public String open(UUID conversationId, HandoffSummary summary) {
        String body;
        try {
            body = json.writeValueAsString(summary);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Devir özeti JSON'a çevrilemedi", e);
        }
        handoffs.save(new Handoff(conversationId, summary.reason(), body, clock.instant()));
        return summary.reason() == HandoffReason.VULNERABILITY ? VULNERABILITY_REPLY : HANDOFF_REPLY;
    }

    public List<Handoff> queue() {
        return handoffs.findAllByOrderByIdAsc();
    }
}
