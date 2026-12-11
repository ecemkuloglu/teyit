package com.teyit.audit;

public enum AuditEventType {
    /** Konuşma başladı; hangi borç kaydına bağlı olduğu. */
    CONVERSATION_STARTED,
    /** Kimlik doğrulama denemesi: sonuç ve hatalı deneme sayısı. Girilen bilgiler kaydedilmez. */
    IDENTITY_CHECK,
    /** Müşterinin mesajı; kimlik aşamasında rakamları gizlenmiş haliyle. */
    USER_MESSAGE,
    /** LLM'in ürettiği, henüz doğrulanmamış taslak. */
    LLM_DRAFT,
    /** Taslaktaki her rakam ve tarihin kontrol sonucu. */
    VERIFICATION,
    /** Konuşma temsilciye devredildi: neden ve özet. */
    HANDOFF,
    /** Müşteriye gerçekten gönderilen cevap; LLM'den mi geldiği, sabit metin mi olduğu. */
    REPLY_SENT
}
