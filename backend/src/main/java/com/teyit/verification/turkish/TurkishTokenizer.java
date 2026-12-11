package com.teyit.verification.turkish;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Metni boşluklardan böler, ₺ işaretini ayrı kelime yapar, baştaki ve sondaki noktalamayı atar.
 * Sayının içindeki nokta ve virgül ("2.300,50") korunur.
 */
final class TurkishTokenizer {

    static final Locale TR = Locale.forLanguageTag("tr");

    private static final Pattern PIECE = Pattern.compile("₺|[^\\s₺]+");
    private static final String LEADING = "(\"'“‘«[";
    private static final String TRAILING = ".,;:!?)\"”»]…";

    private TurkishTokenizer() {
    }

    static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        Matcher m = PIECE.matcher(text);
        while (m.find()) {
            int start = m.start();
            int end = m.end();
            while (start < end && LEADING.indexOf(text.charAt(start)) >= 0) {
                start++;
            }
            while (end > start && TRAILING.indexOf(text.charAt(end - 1)) >= 0) {
                end--;
            }
            if (start == end) {
                continue;
            }
            String raw = text.substring(start, end);
            tokens.add(new Token(raw, base(raw), start, end));
        }
        return tokens;
    }

    private static String base(String raw) {
        String lower = raw.toLowerCase(TR);
        for (int i = 1; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '\'' || c == '’') {
                return lower.substring(0, i);
            }
        }
        return lower;
    }
}
