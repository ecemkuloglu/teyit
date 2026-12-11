package com.teyit.identity;

import com.teyit.verification.turkish.DateMention;
import com.teyit.verification.turkish.TurkishDateExtractor;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Müşteri mesajından TC kimlik son 4 hanesini ve doğum tarihini okur. LLM kullanılmaz:
 * kimliğin doğrulanıp doğrulanmadığına model değil, bu kod karar verir.
 *
 * <p>Doğum tarihi yılıyla yazılmalıdır ("15.03.1985", "15 Mart 1985"). Son 4 hane, tarihin
 * parçası olmayan 4 haneli bir sayıdır; 11 haneli tam numara yazılırsa son 4 hanesi alınır.
 * Birden fazla aday varsa hangisi olduğu belli olmadığı için hiçbiri alınmaz.
 */
@Component
public class IdentityClaimParser {

    private static final Pattern DIGITS = Pattern.compile("(?<!\\d)(\\d{11}|\\d{4})(?!\\d)");

    private final TurkishDateExtractor dateExtractor;
    private final Clock clock;

    public IdentityClaimParser(TurkishDateExtractor dateExtractor, Clock clock) {
        this.dateExtractor = dateExtractor;
        this.clock = clock;
    }

    public IdentityClaim parse(String text) {
        List<DateMention> dates = dateExtractor.extract(text, LocalDate.now(clock));

        LocalDate birthDate = dates.stream()
                .filter(DateMention::yearExplicit)
                .map(DateMention::date)
                .findFirst()
                .orElse(null);

        Set<String> candidates = new LinkedHashSet<>();
        Matcher m = DIGITS.matcher(text);
        while (m.find()) {
            if (insideAny(dates, m.start())) {
                continue;
            }
            String digits = m.group(1);
            candidates.add(digits.substring(digits.length() - 4));
        }
        String last4 = candidates.size() == 1 ? candidates.iterator().next() : null;

        return new IdentityClaim(last4, birthDate);
    }

    private static boolean insideAny(List<DateMention> dates, int position) {
        return dates.stream().anyMatch(d -> position >= d.start() && position < d.end());
    }
}
