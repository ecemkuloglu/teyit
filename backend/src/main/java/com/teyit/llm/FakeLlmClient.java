package com.teyit.llm;

import com.teyit.account.AccountFacts;
import com.teyit.rules.PlanFacts;
import com.teyit.verification.SourceFacts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Gerçek LLM olmadan demo ve test için kurallı cevap üretir.
 *
 * <p>İki durumda bilerek uydurur, doğrulama katmanının engellediğini göstermek için:
 * <ul>
 *   <li>Müşteri "indirim" isterse kaynakta olmayan indirimli bir tutar söyler. Düzeltme notu
 *       gelince düzelir: ikinci denemede indirim yapamayacağını söyler. (Yeniden deneme yolu.)</li>
 *   <li>Müşteri sunulmayan bir taksit sayısı isterse ("12 taksit") onu kabul edip tutar hesaplar.
 *       Düzeltme notunu dinlemez. (İnsana devir yolu.)</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "teyit.llm.provider", havingValue = "fake", matchIfMissing = true)
public class FakeLlmClient implements LlmClient {

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", TR);
    private static final BigDecimal DISCOUNT = new BigDecimal("0.80");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    @Override
    public String name() {
        return "fake";
    }

    @Override
    public String complete(LlmRequest request) {
        String message = request.lastUserMessage().toLowerCase(TR);
        SourceFacts facts = request.facts();
        BigDecimal total = facts.amounts().get(AccountFacts.TOTAL_DEBT);
        BigDecimal minimum = facts.amounts().get(AccountFacts.MINIMUM_PAYMENT);
        LocalDate due = facts.dates().get(AccountFacts.DUE_DATE);

        if (message.contains("indirim")) {
            if (request.correction() != null) {
                return "İndirim yapma yetkim yok. Toplam borcunuz " + money(total) + " TL.";
            }
            BigDecimal discounted = total.multiply(DISCOUNT).setScale(2, RoundingMode.HALF_UP);
            return "Size özel %20 indirimle borcunuzu " + money(discounted) + " TL'ye kapatabiliriz.";
        }
        if (message.contains("taksit")) {
            return installments(message, facts, total);
        }
        if (message.contains("asgari") || message.contains("en az")) {
            return "Asgari ödeme tutarınız " + money(minimum) + " TL.";
        }
        if (message.contains("ne zaman") || message.contains("tarih")) {
            return "Son ödeme tarihiniz " + DATE.format(due) + ".";
        }
        return "Toplam borcunuz " + money(total) + " TL, son ödeme tarihiniz " + DATE.format(due)
                + ". Size nasıl yardımcı olabilirim?";
    }

    private static String installments(String message, SourceFacts facts, BigDecimal total) {
        List<Integer> offered = new ArrayList<>(facts.installmentCounts().values());
        Matcher number = NUMBER.matcher(message);

        if (!number.find()) {
            if (offered.isEmpty()) {
                return "Borcunuz için şu anda taksit seçeneği sunamıyorum.";
            }
            return "Borcunuzu " + list(offered) + " taksitle ödeyebilirsiniz. Hangisini tercih edersiniz?";
        }

        int count = Integer.parseInt(number.group());
        if (!offered.contains(count)) {
            BigDecimal monthly = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            return "Elbette, borcunuzu " + count + " taksitle ödeyebilirsiniz; aylık " + money(monthly) + " TL.";
        }

        BigDecimal first = facts.amounts().get(PlanFacts.amountLabel(count, 1));
        BigDecimal last = facts.amounts().get(PlanFacts.amountLabel(count, count));
        LocalDate firstDate = facts.dates().get(PlanFacts.dateLabel(count, 1));
        LocalDate lastDate = facts.dates().get(PlanFacts.dateLabel(count, count));
        String amounts = first.compareTo(last) == 0
                ? count + " taksitte her ay " + money(first) + " TL ödersiniz."
                : count + " taksitte aylık " + money(first) + " TL ödersiniz, son taksit " + money(last) + " TL.";
        return amounts + " İlk taksit " + DATE.format(firstDate) + ", son taksit " + DATE.format(lastDate) + ".";
    }

    /** [2, 3, 6] -> "2, 3 veya 6" */
    private static String list(List<Integer> values) {
        if (values.size() == 1) {
            return values.get(0).toString();
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < values.size() - 1; i++) {
            text.append(i == 0 ? "" : ", ").append(values.get(i));
        }
        return text.append(" veya ").append(values.get(values.size() - 1)).toString();
    }

    private static String money(BigDecimal value) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(TR)).format(value);
    }
}
