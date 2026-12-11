package com.teyit.llm;

/** Konuşma geçmişindeki bir mesaj. */
public record LlmMessage(Role role, String text) {

    public enum Role {
        USER,
        ASSISTANT
    }
}
