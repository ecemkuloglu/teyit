package com.teyit.verification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Müşteriye söylenmesine izin verilen rakamlar, tarihler ve taksit sayıları, her biri bir etiketle.
 *
 * <p>LLM cevabındaki her tutar, tarih ve taksit sayısı burada bulunmalıdır. Toplam borç gibi
 * kayıttan gelen değerlerin yanında, kural motorunun hesapladığı taksit planları da buraya
 * eklenir. LLM'in kendisi hesap yapıp yeni bir rakam söylerse cevap engellenir.
 *
 * <p>Bir plana ait değerler aynı gruba konur (örn. "3 taksit planı"). Doğrulayıcı, cevapta bir
 * taksit sayısı geçtiğinde ardından gelen taksit tutarı ve tarihlerinin de o gruptan gelmesini
 * ister; böylece "6 taksitte aylık 766,83 TL" gibi planları karıştıran cevaplar engellenir.
 *
 * @param amounts           etiket -> tutar, örn. "toplam borç" -> 2300.50
 * @param dates             etiket -> tarih, örn. "son ödeme tarihi" -> 2027-01-15
 * @param installmentCounts etiket -> taksit sayısı, örn. "3 taksit seçeneği" -> 3
 * @param groups            etiket -> grup, sadece bir plana ait değerler için
 */
public record SourceFacts(Map<String, BigDecimal> amounts, Map<String, LocalDate> dates,
        Map<String, Integer> installmentCounts, Map<String, String> groups) {

    public SourceFacts {
        amounts = Collections.unmodifiableMap(new LinkedHashMap<>(amounts));
        dates = Collections.unmodifiableMap(new LinkedHashMap<>(dates));
        installmentCounts = Collections.unmodifiableMap(new LinkedHashMap<>(installmentCounts));
        groups = Collections.unmodifiableMap(new LinkedHashMap<>(groups));
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Etiketin grubu; gruba ait değilse null. */
    public String groupOf(String label) {
        return groups.get(label);
    }

    /** İki kaynağı birleştirir. Aynı etiket iki tarafta da varsa hata verir. */
    public SourceFacts merge(SourceFacts other) {
        Builder builder = new Builder();
        builder.addAll(this);
        builder.addAll(other);
        return builder.build();
    }

    public static final class Builder {

        private final Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        private final Map<String, LocalDate> dates = new LinkedHashMap<>();
        private final Map<String, Integer> installmentCounts = new LinkedHashMap<>();
        private final Map<String, String> groups = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder amount(String label, BigDecimal value) {
            return amount(label, value, null);
        }

        public Builder amount(String label, BigDecimal value, String group) {
            put(amounts, label, value);
            putGroup(label, group);
            return this;
        }

        public Builder date(String label, LocalDate value) {
            return date(label, value, null);
        }

        public Builder date(String label, LocalDate value, String group) {
            put(dates, label, value);
            putGroup(label, group);
            return this;
        }

        public Builder installmentCount(String label, Integer value) {
            return installmentCount(label, value, null);
        }

        public Builder installmentCount(String label, Integer value, String group) {
            put(installmentCounts, label, value);
            putGroup(label, group);
            return this;
        }

        public SourceFacts build() {
            return new SourceFacts(amounts, dates, installmentCounts, groups);
        }

        private void addAll(SourceFacts facts) {
            facts.amounts.forEach((label, value) -> amount(label, value, facts.groupOf(label)));
            facts.dates.forEach((label, value) -> date(label, value, facts.groupOf(label)));
            facts.installmentCounts.forEach((label, value) -> installmentCount(label, value, facts.groupOf(label)));
        }

        private void putGroup(String label, String group) {
            if (group != null) {
                put(groups, label, group);
            }
        }

        private static <T> void put(Map<String, T> map, String label, T value) {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(value, "value");
            if (map.putIfAbsent(label, value) != null) {
                throw new IllegalArgumentException("Aynı etiket iki kez eklendi: " + label);
            }
        }
    }
}
