package com.teyit.identity;

public enum IdentityStatus {
    /** Kimlik henüz doğrulanmadı; borç bilgisi paylaşılmaz, LLM'e müşteri verisi gitmez. */
    PENDING,
    /** Kimlik doğrulandı. */
    VERIFIED,
    /** Çok fazla hatalı deneme; bu konuşmada artık borç bilgisi paylaşılmaz. */
    LOCKED
}
