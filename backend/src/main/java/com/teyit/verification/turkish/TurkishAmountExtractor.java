package com.teyit.verification.turkish;

import com.teyit.verification.turkish.TurkishNumberParser.NumberMatch;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Metindeki TL tutarlarını bulur.
 *
 * <p>Bir sayı ancak yanında para birimi varsa tutar sayılır: "2.300 TL", "iki bin lira", "₺450",
 * "75 kuruş", "iki bin lira elli kuruş". Para birimi olmayan sayılar ("3 taksit", "bir plan")
 * tutar değildir; böylece doğrulama katmanı sadece gerçek tutarları kaynak veriyle karşılaştırır.
 */
@Component
public class TurkishAmountExtractor {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public List<AmountMention> extract(String text) {
        List<Token> tokens = TurkishTokenizer.tokenize(text);
        List<AmountMention> mentions = new ArrayList<>();

        int i = 0;
        while (i < tokens.size()) {
            Token token = tokens.get(i);

            if (token.base().equals("₺")) {
                Optional<NumberMatch> number = TurkishNumberParser.parse(tokens, i + 1);
                if (number.isPresent()) {
                    int last = i + number.get().tokenCount();
                    mentions.add(mention(text, number.get().value(), tokens.get(i), tokens.get(last)));
                    i = last + 1;
                    continue;
                }
                i++;
                continue;
            }

            Optional<NumberMatch> number = TurkishNumberParser.parse(tokens, i);
            if (number.isPresent()) {
                int next = i + number.get().tokenCount();

                if (next < tokens.size() && isLira(tokens.get(next))) {
                    BigDecimal value = number.get().value();
                    int last = next;
                    Optional<NumberMatch> kurus = TurkishNumberParser.parse(tokens, next + 1);
                    if (kurus.isPresent()) {
                        int kurusWord = next + 1 + kurus.get().tokenCount();
                        if (kurusWord < tokens.size() && isKurus(tokens.get(kurusWord))) {
                            value = value.add(kurus.get().value().divide(HUNDRED));
                            last = kurusWord;
                        }
                    }
                    mentions.add(mention(text, value, token, tokens.get(last)));
                    i = last + 1;
                    continue;
                }

                if (next < tokens.size() && isKurus(tokens.get(next))) {
                    BigDecimal value = number.get().value().divide(HUNDRED);
                    mentions.add(mention(text, value, token, tokens.get(next)));
                    i = next + 1;
                    continue;
                }
            }
            i++;
        }
        return mentions;
    }

    private static boolean isLira(Token token) {
        String word = token.base();
        return word.equals("tl") || word.equals("try") || word.startsWith("lira");
    }

    private static boolean isKurus(Token token) {
        String word = token.base();
        return word.startsWith("kuruş") || word.equals("krş");
    }

    private static AmountMention mention(String text, BigDecimal value, Token first, Token last) {
        return new AmountMention(
                value.setScale(2, RoundingMode.HALF_UP),
                text.substring(first.start(), last.end()),
                first.start(),
                last.end());
    }
}
