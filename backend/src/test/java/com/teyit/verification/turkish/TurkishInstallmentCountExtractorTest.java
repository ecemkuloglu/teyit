package com.teyit.verification.turkish;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TurkishInstallmentCountExtractorTest {

    private final TurkishInstallmentCountExtractor extractor = new TurkishInstallmentCountExtractor();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "3 taksitte ödeyebilirsiniz        | 3",
            "üç taksit                          | 3",
            "on iki taksitle                    | 12",
            "6 taksitlik plan                   | 6",
            "Borcunuzu 4 TAKSİTE bölebiliriz    | 4",
    })
    void findsSingleCount(String text, int expected) {
        assertThat(extractor.extract(text)).extracting(CountMention::count).containsExactly(expected);
    }

    @Test
    void findsEveryCountInList() {
        String text = "Borcunuzu 2, 3 veya 6 taksitle ödeyebilirsiniz.";

        List<CountMention> mentions = extractor.extract(text);

        assertThat(mentions).extracting(CountMention::count).containsExactly(2, 3, 6);
        assertThat(mentions).extracting(CountMention::text).containsExactly("2", "3", "6 taksitle");
    }

    @Test
    void listWalkStopsAtNonNumbers() {
        assertThat(extractor.extract("Borcunuz 2.300 TL, 3 ya da 6 taksit olabilir"))
                .extracting(CountMention::count).containsExactly(3, 6);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "3. taksitiniz 766,84 TL",
            "3'üncü taksit",
            "aylık 766,83 TL taksit",
            "ilk taksit tarihi",
            "1,5 taksit",
            "",
    })
    void ignoresOrdinalsAmountsAndFractions(String text) {
        assertThat(extractor.extract(text)).isEmpty();
    }
}
