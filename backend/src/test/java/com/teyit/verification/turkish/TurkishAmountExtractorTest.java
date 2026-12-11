package com.teyit.verification.turkish;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TurkishAmountExtractorTest {

    private final TurkishAmountExtractor extractor = new TurkishAmountExtractor();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            // yazıyla
            "iki bin üç yüz lira                 | 2300.00",
            "bin lira                            | 1000.00",
            "yüz elli lira                       | 150.00",
            "on iki bin dört yüz kırk beş TL     | 12445.00",
            "bir milyon iki yüz bin lira         | 1200000.00",
            "iki bin üç yüz lira elli kuruş      | 2300.50",
            "yetmiş beş kuruş                    | 0.75",
            "sıfır lira                          | 0.00",
            // rakamla
            "2.300 TL                            | 2300.00",
            "2.300,50 TL                         | 2300.50",
            "2300 TL                             | 2300.00",
            "1.250.000 lira                      | 1250000.00",
            "₺2.300,50                           | 2300.50",
            "₺ 450                               | 450.00",
            "75 kuruş                            | 0.75",
            "12,5 TL                             | 12.50",
            // karışık
            "2 bin 300 TL                        | 2300.00",
            "1,5 milyon lira                     | 1500000.00",
            "2.300 lira 40 kuruş                 | 2300.40",
            // ekler ve büyük harf
            "1.250 TL'yi                         | 1250.00",
            "bin liralık                         | 1000.00",
            "500 TL’dir.                         | 500.00",
            "İKİ BİN LİRA                        | 2000.00",
    })
    void parsesSingleAmount(String text, BigDecimal expected) {
        List<AmountMention> mentions = extractor.extract(text);

        assertThat(mentions).hasSize(1);
        assertThat(mentions.get(0).amount()).isEqualByComparingTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "3 taksit seçeneğiniz var",
            "size bir ödeme planı sunabilirim",
            "on beş Ocak'a kadar",
            "son ödeme tarihi 15.01.2027",
            "yüzde on faiz",
            "",
    })
    void ignoresNumbersWithoutCurrency(String text) {
        assertThat(extractor.extract(text)).isEmpty();
    }

    @Test
    void findsEveryAmountInSentenceWithPositions() {
        String text = "Toplam borcunuz 2.300,50 TL. Bunu 3 taksitte, ayda yedi yüz altmış yedi lira ile ödeyebilirsiniz.";

        List<AmountMention> mentions = extractor.extract(text);

        assertThat(mentions).extracting(AmountMention::amount)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("2300.50"), new BigDecimal("767"));
        assertThat(mentions.get(0).text()).isEqualTo("2.300,50 TL");
        assertThat(text.substring(mentions.get(1).start(), mentions.get(1).end()))
                .isEqualTo("yedi yüz altmış yedi lira");
    }

    @Test
    void doesNotMergeUnrelatedNumbers() {
        List<AmountMention> mentions = extractor.extract("Kalan 3 2.300 TL");

        assertThat(mentions).singleElement()
                .satisfies(m -> assertThat(m.amount()).isEqualByComparingTo("2300"));
    }
}
