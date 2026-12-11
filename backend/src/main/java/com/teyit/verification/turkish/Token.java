package com.teyit.verification.turkish;

/**
 * Metindeki bir kelime.
 *
 * @param raw   metinde göründüğü hali (baştaki/sondaki noktalama hariç)
 * @param base  küçük harfli, kesme işaretinden sonraki eki atılmış hali ("TL'yi" -> "tl")
 * @param start metindeki başlangıç konumu
 * @param end   metindeki bitiş konumu (hariç)
 */
record Token(String raw, String base, int start, int end) {
}
