package com.teyit.verification.turkish;

/**
 * Metinde geçen bir taksit sayısı.
 *
 * @param count taksit sayısı
 * @param text  metinde geçtiği hali, örn. "3 taksitte"
 * @param start metindeki başlangıç konumu
 * @param end   metindeki bitiş konumu (hariç)
 */
public record CountMention(int count, String text, int start, int end) {
}
