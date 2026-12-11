package com.teyit.verification.turkish;

import java.math.BigDecimal;

/**
 * Metinde geçen bir para tutarı (TL).
 *
 * @param amount iki ondalıklı tutar
 * @param text   metinde geçtiği hali, örn. "2.300,50 TL"
 * @param start  metindeki başlangıç konumu
 * @param end    metindeki bitiş konumu (hariç)
 */
public record AmountMention(BigDecimal amount, String text, int start, int end) {
}
