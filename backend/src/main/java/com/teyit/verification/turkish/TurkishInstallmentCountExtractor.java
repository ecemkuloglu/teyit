package com.teyit.verification.turkish;

import com.teyit.verification.turkish.TurkishNumberParser.NumberMatch;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Metindeki taksit sayılarını bulur: "3 taksitte", "on iki taksitle", "2, 3 veya 6 taksit".
 *
 * <p>Sıra sayıları taksit sayısı değildir ve atlanır: "3. taksitiniz", "3'üncü taksit".
 * Listelerde ("2, 3 veya 6 taksit") geriye doğru sadece rakamla yazılmış sayılar toplanır.
 */
@Component
public class TurkishInstallmentCountExtractor {

    private static final Set<String> CONNECTORS = Set.of("veya", "ya", "da", "de", "ve", "ile", "yahut");

    public List<CountMention> extract(String text) {
        List<Token> tokens = TurkishTokenizer.tokenize(text);
        List<CountMention> mentions = new ArrayList<>();

        int i = 0;
        while (i < tokens.size()) {
            Optional<NumberMatch> number = TurkishNumberParser.parse(tokens, i);
            if (number.isPresent()) {
                int next = i + number.get().tokenCount();
                Token last = tokens.get(next - 1);
                Optional<Integer> count = wholeNumber(number.get().value());
                if (count.isPresent() && next < tokens.size() && isInstallment(tokens.get(next))
                        && !isOrdinal(text, last)) {
                    mentions.addAll(listBefore(text, tokens, i));
                    mentions.add(new CountMention(count.get(), text.substring(tokens.get(i).start(),
                            tokens.get(next).end()), tokens.get(i).start(), tokens.get(next).end()));
                    i = next + 1;
                    continue;
                }
            }
            i++;
        }
        return mentions;
    }

    /** "2, 3 veya 6 taksit" içinde 6'dan önceki 2 ve 3. */
    private static List<CountMention> listBefore(String text, List<Token> tokens, int countStart) {
        List<CountMention> found = new ArrayList<>();
        for (int j = countStart - 1; j >= 0; j--) {
            Token token = tokens.get(j);
            if (CONNECTORS.contains(token.base())) {
                continue;
            }
            BigDecimal digits = TurkishNumberParser.parseDigits(token.base());
            Optional<Integer> count = digits == null ? Optional.empty() : wholeNumber(digits);
            if (count.isEmpty() || isOrdinal(text, token) || !followedByListSeparator(text, token, tokens, j)) {
                break;
            }
            found.add(0, new CountMention(count.get(), token.raw(), token.start(), token.end()));
        }
        return found;
    }

    /** Listedeki bir sayıdan sonra virgül ya da bağlaç gelmelidir. */
    private static boolean followedByListSeparator(String text, Token token, List<Token> tokens, int index) {
        if (token.end() < text.length() && text.charAt(token.end()) == ',') {
            return true;
        }
        return index + 1 < tokens.size() && CONNECTORS.contains(tokens.get(index + 1).base());
    }

    private static boolean isInstallment(Token token) {
        return token.base().startsWith("taksit");
    }

    /** "3." ya da "3'üncü" sıra sayısıdır. */
    private static boolean isOrdinal(String text, Token token) {
        if (!token.raw().equals(token.base()) && token.raw().matches(".*\\d['’].*")) {
            return true;
        }
        return token.end() < text.length() && text.charAt(token.end()) == '.';
    }

    private static Optional<Integer> wholeNumber(BigDecimal value) {
        if (value.stripTrailingZeros().scale() > 0 || value.signum() <= 0 || value.compareTo(BigDecimal.valueOf(120)) > 0) {
            return Optional.empty();
        }
        return Optional.of(value.intValueExact());
    }
}
