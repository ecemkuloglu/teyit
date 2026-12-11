package com.teyit.verification.turkish;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Belirli bir kelimeden başlayan en uzun geçerli sayıyı okur.
 * Yazıyla ("iki bin üç yüz"), rakamla ("2.300,50") ve karışık ("2 bin 300", "1,5 milyon") yazımı tanır.
 * Türkçe dışı dizilimlerde ("iki iki", "on yirmi") orada durur.
 */
final class TurkishNumberParser {

    record NumberMatch(BigDecimal value, int tokenCount) {
    }

    private static final Map<String, Integer> UNITS = Map.of(
            "bir", 1, "iki", 2, "üç", 3, "dört", 4, "beş", 5,
            "altı", 6, "yedi", 7, "sekiz", 8, "dokuz", 9);

    private static final Map<String, Integer> TENS = Map.of(
            "on", 10, "yirmi", 20, "otuz", 30, "kırk", 40, "elli", 50,
            "altmış", 60, "yetmiş", 70, "seksen", 80, "doksan", 90);

    private static final Map<String, Long> SCALES = Map.of(
            "bin", 1_000L, "milyon", 1_000_000L, "milyar", 1_000_000_000L);

    /** Türk yazımı, binlik nokta ile: 2.300 / 1.250.000 / 2.300,50 */
    private static final Pattern GROUPED = Pattern.compile("\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?");
    /** Binlik ayırıcısız, ondalık virgül ile: 2300 / 12,5 */
    private static final Pattern PLAIN = Pattern.compile("\\d+(,\\d{1,2})?");
    /** Ondalık nokta ile: 12.50 */
    private static final Pattern DOT_DECIMAL = Pattern.compile("\\d+\\.\\d{1,2}");

    private TurkishNumberParser() {
    }

    static Optional<NumberMatch> parse(List<Token> tokens, int from) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal group = BigDecimal.ZERO;
        boolean hasHundreds = false;
        boolean hasTens = false;
        boolean hasUnits = false;
        boolean groupFromDigits = false;
        long lastScale = Long.MAX_VALUE;

        int i = from;
        for (; i < tokens.size(); i++) {
            String word = tokens.get(i).base();
            boolean groupEmpty = !hasHundreds && !hasTens && !hasUnits && !groupFromDigits;
            BigDecimal digits = parseDigits(word);

            if (digits != null) {
                if (!groupEmpty) {
                    break;
                }
                group = digits;
                groupFromDigits = true;
            } else if (word.equals("sıfır")) {
                if (i == from) {
                    return Optional.of(new NumberMatch(BigDecimal.ZERO, 1));
                }
                break;
            } else if (UNITS.containsKey(word)) {
                if (hasUnits || groupFromDigits) {
                    break;
                }
                group = group.add(BigDecimal.valueOf(UNITS.get(word)));
                hasUnits = true;
            } else if (TENS.containsKey(word)) {
                if (hasTens || hasUnits || groupFromDigits) {
                    break;
                }
                group = group.add(BigDecimal.valueOf(TENS.get(word)));
                hasTens = true;
            } else if (word.equals("yüz")) {
                if (hasHundreds || hasTens || groupFromDigits) {
                    break;
                }
                BigDecimal multiplier = hasUnits ? group : BigDecimal.ONE;
                group = multiplier.multiply(BigDecimal.valueOf(100));
                hasHundreds = true;
                hasUnits = false;
            } else if (SCALES.containsKey(word)) {
                long scale = SCALES.get(word);
                if (scale >= lastScale) {
                    break;
                }
                BigDecimal multiplier = groupEmpty ? BigDecimal.ONE : group;
                total = total.add(multiplier.multiply(BigDecimal.valueOf(scale)));
                group = BigDecimal.ZERO;
                hasHundreds = hasTens = hasUnits = groupFromDigits = false;
                lastScale = scale;
            } else {
                break;
            }
        }

        if (i == from) {
            return Optional.empty();
        }
        return Optional.of(new NumberMatch(total.add(group), i - from));
    }

    static BigDecimal parseDigits(String word) {
        if (GROUPED.matcher(word).matches()) {
            return new BigDecimal(word.replace(".", "").replace(',', '.'));
        }
        if (PLAIN.matcher(word).matches()) {
            return new BigDecimal(word.replace(',', '.'));
        }
        if (DOT_DECIMAL.matcher(word).matches()) {
            return new BigDecimal(word);
        }
        return null;
    }
}
