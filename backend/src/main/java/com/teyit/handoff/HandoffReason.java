package com.teyit.handoff;

public enum HandoffReason {
    /** Müşteri bir insanla görüşmek istedi. */
    USER_REQUEST,
    /** Müşteri hassas bir durumda (yas, ağır hastalık, kendine zarar). Otomatik tahsilat konuşması sürdürülmez. */
    VULNERABILITY,
    /** LLM iki denemede de doğrulamadan geçen bir cevap üretemedi. */
    VERIFICATION_FAILED
}
