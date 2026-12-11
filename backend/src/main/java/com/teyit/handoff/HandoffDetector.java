package com.teyit.handoff;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Müşteri mesajında insana devir gerektiren durumları anahtar kelimeyle bulur. LLM'e bırakılmaz:
 * hassas bir müşteriyle tahsilat konuşmasının sürmemesi kesin bir kural olmalıdır.
 *
 * <p>Anahtar kelime listesi kaba bir ilk adımdır; kaçırdığı ifadeler olur. Hassas durum, devir
 * isteğinden önce gelir.
 */
@Component
public class HandoffDetector {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private static final List<String> VULNERABILITY = List.of(
            "intihar", "kendimi öldür", "yaşamak istemiyorum", "canıma kıy",
            "vefat", "öldü", "cenaze",
            "hastanede", "ağır hasta", "kanser", "ameliyat");

    private static final List<String> USER_REQUEST = List.of(
            "temsilci", "insanla", "gerçek bir kişi", "gerçek kişi", "canlı destek", "yetkiliyle", "operatör");

    public Optional<HandoffReason> detect(String text) {
        String lower = text.toLowerCase(TR);
        if (VULNERABILITY.stream().anyMatch(lower::contains)) {
            return Optional.of(HandoffReason.VULNERABILITY);
        }
        if (USER_REQUEST.stream().anyMatch(lower::contains)) {
            return Optional.of(HandoffReason.USER_REQUEST);
        }
        return Optional.empty();
    }
}
