package com.teyit.verification.turkish;

import java.time.LocalDate;

/**
 * Metinde geçen bir tarih.
 *
 * @param date         tarih; yıl yazılmadıysa bugüne en yakın yıl seçilir
 * @param yearExplicit yıl metinde açıkça yazılmışsa true
 * @param text         metinde geçtiği hali, örn. "15 Ocak 2027'de"
 * @param start        metindeki başlangıç konumu
 * @param end          metindeki bitiş konumu (hariç)
 */
public record DateMention(LocalDate date, boolean yearExplicit, String text, int start, int end) {
}
