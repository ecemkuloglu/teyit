package com.teyit.verification.turkish;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TurkishDateExtractorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private final TurkishDateExtractor extractor = new TurkishDateExtractor();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "15 Ocak 2027              | 2027-01-15 | true",
            "15.01.2027                | 2027-01-15 | true",
            "15/01/2027                | 2027-01-15 | true",
            "5.1.2027'de               | 2027-01-05 | true",
            "on beş Ocak 2027          | 2027-01-15 | true",
            "otuz bir Aralık 2026      | 2026-12-31 | true",
            "1 Şubat'ta                | 2027-02-01 | false",
            "15 Ocak'a kadar           | 2027-01-15 | false",
            "20 Kasım'da               | 2026-11-20 | false",
            "3 ŞUBAT                   | 2027-02-03 | false",
            "yirmi Aralık              | 2026-12-20 | false",
            "12 ağustosta              | 2026-08-12 | false",
    })
    void parsesSingleDate(String text, LocalDate expected, boolean yearExplicit) {
        List<DateMention> mentions = extractor.extract(text, TODAY);

        assertThat(mentions).singleElement().satisfies(m -> {
            assertThat(m.date()).isEqualTo(expected);
            assertThat(m.yearExplicit()).isEqualTo(yearExplicit);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "31 Şubat 2027",
            "32.01.2027",
            "15.13.2027",
            "3 taksit",
            "2.300 TL",
            "",
    })
    void ignoresInvalidOrMissingDates(String text) {
        assertThat(extractor.extract(text, TODAY)).isEmpty();
    }

    @Test
    void findsEveryDateInSentenceWithPositions() {
        String text = "İlk taksit 15 Ocak 2027'de, ikincisi 15.02.2027 tarihinde.";

        List<DateMention> mentions = extractor.extract(text, TODAY);

        assertThat(mentions).extracting(DateMention::date)
                .containsExactly(LocalDate.of(2027, 1, 15), LocalDate.of(2027, 2, 15));
        assertThat(mentions.get(0).text()).isEqualTo("15 Ocak 2027'de");
        assertThat(mentions.get(1).text()).isEqualTo("15.02.2027");
    }
}
