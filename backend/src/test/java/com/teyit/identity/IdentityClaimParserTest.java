package com.teyit.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.teyit.verification.turkish.TurkishDateExtractor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IdentityClaimParserTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final Clock CLOCK = Clock.fixed(
            LocalDate.of(2026, 12, 7).atStartOfDay(ISTANBUL).toInstant(), ISTANBUL);

    private final IdentityClaimParser parser = new IdentityClaimParser(new TurkishDateExtractor(), CLOCK);

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', nullValues = "-", value = {
            "4821, 15.03.1985                                  | 4821 | 1985-03-15",
            "son dört hanem 4821 doğum tarihim 15 Mart 1985    | 4821 | 1985-03-15",
            "15/03/1985 ve 4821                                | 4821 | 1985-03-15",
            "12345674821 15.03.1985                            | 4821 | 1985-03-15",
            "4821                                              | 4821 | -",
            "15 Mart 1985                                      | -    | 1985-03-15",
            "15 Mart'ta doğdum, 4821                           | 4821 | -",
            "4821 ve 7390, 15.03.1985                          | -    | 1985-03-15",
            "merhaba borcum ne kadar                           | -    | -",
            "123 15.03.1985                                    | -    | 1985-03-15",
    })
    void parsesLastFourDigitsAndBirthDate(String text, String expectedLast4, LocalDate expectedBirthDate) {
        IdentityClaim claim = parser.parse(text);

        assertThat(claim.nationalIdLast4()).isEqualTo(expectedLast4);
        assertThat(claim.birthDate()).isEqualTo(expectedBirthDate);
    }
}
