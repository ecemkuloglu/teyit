package com.teyit.llm;

/** LLM sağlayıcısı. Gerçek sağlayıcılar bu arayüzün arkasına eklenir; geri kalan kod değişmez. */
public interface LlmClient {

    /** Sağlayıcının adı; denetim kaydına yazılır. */
    String name();

    /** Müşteriye gönderilecek cevabın taslağını üretir. Taslak doğrulanmadan gönderilmez. */
    String complete(LlmRequest request);
}
