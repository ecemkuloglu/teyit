package com.teyit.verification.turkish;

import com.teyit.verification.turkish.TurkishNumberParser.NumberMatch;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Metindeki tarihleri bulur: "15.01.2027", "15/01/2027", "15 Ocak 2027", "on beş Ocak'ta".
 *
 * <p>Yıl yazılmadıysa bugüne en yakın yıl seçilir: 7 Aralık 2026'da "15 Ocak" 2027'ye,
 * "20 Kasım" 2026'ya karşılık gelir. Takvimde olmayan tarihler ("31 Şubat") atlanır.
 */
@Component
public class TurkishDateExtractor {

    private static final Pattern NUMERIC = Pattern.compile("(\\d{1,2})[./](\\d{1,2})[./](\\d{4})");
    private static final Pattern YEAR = Pattern.compile("(19|20)\\d{2}");

    /** Ay adları; "ocağ" ve "aralığ" ünsüz yumuşaması için ("ocağın", "aralığa"). */
    private static final Map<String, Integer> MONTHS = Map.ofEntries(
            Map.entry("ocak", 1), Map.entry("ocağ", 1),
            Map.entry("şubat", 2), Map.entry("mart", 3), Map.entry("nisan", 4),
            Map.entry("mayıs", 5), Map.entry("haziran", 6), Map.entry("temmuz", 7),
            Map.entry("ağustos", 8), Map.entry("eylül", 9), Map.entry("ekim", 10),
            Map.entry("kasım", 11), Map.entry("aralık", 12), Map.entry("aralığ", 12));

    /** Kesme işaretsiz yazılan ekin ("ocakta", "kasımda") en fazla uzunluğu. */
    private static final int MAX_SUFFIX = 4;

    public List<DateMention> extract(String text, LocalDate today) {
        List<Token> tokens = TurkishTokenizer.tokenize(text);
        List<DateMention> mentions = new ArrayList<>();

        int i = 0;
        while (i < tokens.size()) {
            Token token = tokens.get(i);

            Matcher numeric = NUMERIC.matcher(token.base());
            if (numeric.matches()) {
                toDate(Integer.parseInt(numeric.group(3)), Integer.parseInt(numeric.group(2)),
                        Integer.parseInt(numeric.group(1)))
                        .ifPresent(date -> mentions.add(mention(text, date, true, token, token)));
                i++;
                continue;
            }

            Optional<NumberMatch> number = TurkishNumberParser.parse(tokens, i);
            if (number.isPresent()) {
                int monthIndex = i + number.get().tokenCount();
                Optional<Integer> day = dayOf(number.get().value());
                Optional<Integer> month = monthIndex < tokens.size()
                        ? monthOf(tokens.get(monthIndex))
                        : Optional.empty();

                if (day.isPresent() && month.isPresent()) {
                    int yearIndex = monthIndex + 1;
                    boolean hasYear = yearIndex < tokens.size()
                            && YEAR.matcher(tokens.get(yearIndex).base()).matches();
                    int last = hasYear ? yearIndex : monthIndex;

                    Optional<LocalDate> date = hasYear
                            ? toDate(Integer.parseInt(tokens.get(yearIndex).base()), month.get(), day.get())
                            : nearest(month.get(), day.get(), today);

                    if (date.isPresent()) {
                        mentions.add(mention(text, date.get(), hasYear, token, tokens.get(last)));
                        i = last + 1;
                        continue;
                    }
                }
            }
            i++;
        }
        return mentions;
    }

    private static Optional<Integer> dayOf(BigDecimal value) {
        if (value.stripTrailingZeros().scale() > 0) {
            return Optional.empty();
        }
        int day = value.intValue();
        return day >= 1 && day <= 31 ? Optional.of(day) : Optional.empty();
    }

    private static Optional<Integer> monthOf(Token token) {
        String word = token.base();
        for (Map.Entry<String, Integer> month : MONTHS.entrySet()) {
            String name = month.getKey();
            if (word.startsWith(name) && word.length() - name.length() <= MAX_SUFFIX) {
                return Optional.of(month.getValue());
            }
        }
        return Optional.empty();
    }

    private static Optional<LocalDate> nearest(int month, int day, LocalDate today) {
        LocalDate best = null;
        long bestDistance = Long.MAX_VALUE;
        for (int year = today.getYear() - 1; year <= today.getYear() + 1; year++) {
            Optional<LocalDate> candidate = toDate(year, month, day);
            if (candidate.isEmpty()) {
                continue;
            }
            long distance = Math.abs(ChronoUnit.DAYS.between(today, candidate.get()));
            if (distance < bestDistance) {
                best = candidate.get();
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    private static Optional<LocalDate> toDate(int year, int month, int day) {
        try {
            return Optional.of(LocalDate.of(year, month, day));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    private static DateMention mention(String text, LocalDate date, boolean yearExplicit, Token first, Token last) {
        return new DateMention(date, yearExplicit, text.substring(first.start(), last.end()), first.start(), last.end());
    }
}
