package com.teyit.verification;

import com.teyit.verification.Check.Kind;
import com.teyit.verification.Check.Problem;
import com.teyit.verification.turkish.AmountMention;
import com.teyit.verification.turkish.CountMention;
import com.teyit.verification.turkish.DateMention;
import com.teyit.verification.turkish.TurkishAmountExtractor;
import com.teyit.verification.turkish.TurkishDateExtractor;
import com.teyit.verification.turkish.TurkishInstallmentCountExtractor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;

/**
 * LLM cevabındaki her tutar, tarih ve taksit sayısını kaynak veriyle karşılaştırır.
 *
 * <p>Tek tek değerler: tutarlar kuruşu kuruşuna eşleşmelidir. Yılı yazılmış tarihler gün, ay ve
 * yılıyla eşleşmelidir; yılı yazılmamış tarihler ("15 Ocak'a kadar") kaynakta aynı gün ve aya sahip
 * bir tarihle eşleşir. Taksit sayıları ("3 taksitte") kural motorunun izin verdiği sayılardan biri olmalıdır.
 *
 * <p>Plan tutarlılığı: cevap baştan sona okunur. Bir taksit sayısı geçtiğinde o planın grubu
 * "konuşulan plan" olur; ardından gelen ve sadece planlara ait olan tutar ve tarihler o plandan
 * gelmelidir. Art arda sayılan seçenekler ("3 veya 6 taksit") birlikte konuşulan plan olur. Henüz
 * taksit sayısı geçmemişse, plan değerlerinin hepsi aynı plandan gelmelidir. Toplam borç gibi bir
 * plana ait olmayan değerler bu kurala girmez.
 *
 * <p>Sonuç tek başına bir şey engellemez: cevabı müşteriye gönderip göndermemeye konuşma akışı karar verir.
 */
@Service
public class ResponseVerifier {

    private final TurkishAmountExtractor amountExtractor;
    private final TurkishDateExtractor dateExtractor;
    private final TurkishInstallmentCountExtractor countExtractor;
    private final Clock clock;

    public ResponseVerifier(TurkishAmountExtractor amountExtractor, TurkishDateExtractor dateExtractor,
            TurkishInstallmentCountExtractor countExtractor, Clock clock) {
        this.amountExtractor = amountExtractor;
        this.dateExtractor = dateExtractor;
        this.countExtractor = countExtractor;
        this.clock = clock;
    }

    /** Cevapta bulunan bir değer ve kaynakta eşleştiği bütün etiketler. */
    private record Found(Kind kind, String text, int start, int end, String value, List<String> labels) {
    }

    public VerificationResult verify(String reply, SourceFacts facts) {
        List<Found> found = new ArrayList<>();

        for (AmountMention m : amountExtractor.extract(reply)) {
            found.add(new Found(Kind.AMOUNT, m.text(), m.start(), m.end(), m.amount().toPlainString(),
                    labels(facts.amounts(), v -> v.compareTo(m.amount()) == 0)));
        }
        for (DateMention m : dateExtractor.extract(reply, LocalDate.now(clock))) {
            if (m.yearExplicit()) {
                found.add(new Found(Kind.DATE, m.text(), m.start(), m.end(), m.date().toString(),
                        labels(facts.dates(), v -> v.equals(m.date()))));
            } else {
                MonthDay monthDay = MonthDay.from(m.date());
                found.add(new Found(Kind.DATE, m.text(), m.start(), m.end(), monthDay.toString(),
                        labels(facts.dates(), v -> MonthDay.from(v).equals(monthDay))));
            }
        }
        for (CountMention m : countExtractor.extract(reply)) {
            found.add(new Found(Kind.INSTALLMENT_COUNT, m.text(), m.start(), m.end(), String.valueOf(m.count()),
                    labels(facts.installmentCounts(), v -> v == m.count())));
        }
        found.sort(Comparator.comparingInt(Found::start));

        return new VerificationResult(checkInOrder(found, facts));
    }

    private static List<Check> checkInOrder(List<Found> found, SourceFacts facts) {
        List<Check> checks = new ArrayList<>();
        Set<String> plan = null; // konuşulan plan(lar); null: henüz belli değil
        boolean previousWasCount = false;

        for (Found f : found) {
            if (f.labels().isEmpty()) {
                checks.add(check(f, null, Problem.NOT_IN_SOURCE));
                previousWasCount = false;
                continue;
            }

            if (f.kind() == Kind.INSTALLMENT_COUNT) {
                Set<String> groups = groupsOf(f.labels(), facts);
                if (!groups.isEmpty()) {
                    if (previousWasCount && plan != null) {
                        plan.addAll(groups);
                    } else {
                        plan = groups;
                    }
                }
                checks.add(check(f, f.labels().get(0), null));
                previousWasCount = true;
                continue;
            }
            previousWasCount = false;

            String accountLevel = f.labels().stream().filter(l -> facts.groupOf(l) == null).findFirst().orElse(null);
            if (accountLevel != null) {
                checks.add(check(f, accountLevel, null));
                continue;
            }

            Set<String> groups = groupsOf(f.labels(), facts);
            if (plan == null) {
                plan = groups;
                checks.add(check(f, f.labels().get(0), null));
                continue;
            }
            Set<String> common = new LinkedHashSet<>(groups);
            common.retainAll(plan);
            if (common.isEmpty()) {
                checks.add(check(f, f.labels().get(0), Problem.PLAN_MISMATCH));
                continue;
            }
            plan = common;
            String label = f.labels().stream().filter(l -> common.contains(facts.groupOf(l))).findFirst().orElseThrow();
            checks.add(check(f, label, null));
        }
        return checks;
    }

    private static Check check(Found f, String label, Problem problem) {
        return new Check(f.kind(), f.text(), f.start(), f.end(), f.value(), label, problem);
    }

    private static Set<String> groupsOf(List<String> labels, SourceFacts facts) {
        Set<String> groups = new LinkedHashSet<>();
        for (String label : labels) {
            String group = facts.groupOf(label);
            if (group != null) {
                groups.add(group);
            }
        }
        return groups;
    }

    private static <T> List<String> labels(Map<String, T> facts, Predicate<T> matches) {
        return facts.entrySet().stream()
                .filter(e -> matches.test(e.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }
}
