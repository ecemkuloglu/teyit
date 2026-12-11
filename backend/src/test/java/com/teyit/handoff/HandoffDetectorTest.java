package com.teyit.handoff;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class HandoffDetectorTest {

    private final HandoffDetector detector = new HandoffDetector();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "Bir temsilciyle görüşmek istiyorum      | USER_REQUEST",
            "Gerçek bir kişiyle konuşabilir miyim?   | USER_REQUEST",
            "İnsanla konuşmak istiyorum              | USER_REQUEST",
            "CANLI DESTEK lütfen                     | USER_REQUEST",
            "Annem geçen hafta vefat etti            | VULNERABILITY",
            "Hastanede yatıyorum, ödeyemiyorum       | VULNERABILITY",
            "Artık yaşamak istemiyorum               | VULNERABILITY",
            "İntihar etmeyi düşünüyorum              | VULNERABILITY",
    })
    void detects(String text, HandoffReason expected) {
        assertThat(detector.detect(text)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Borcum ne kadar?",
            "3 taksit olur mu?",
            "İşimi kaybettim, taksit yapabilir misiniz?",
            "4821, 15.03.1985",
    })
    void ignoresOrdinaryMessages(String text) {
        assertThat(detector.detect(text)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Temsilciyle görüşmek istiyorum ama annem vefat etti"})
    void vulnerabilityWinsOverRequest(String text) {
        assertThat(detector.detect(text)).contains(HandoffReason.VULNERABILITY);
    }
}
