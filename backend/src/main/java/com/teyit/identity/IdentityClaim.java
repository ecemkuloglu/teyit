package com.teyit.identity;

import java.time.LocalDate;

/**
 * Müşterinin mesajından okunan kimlik bilgileri. Bulunamayan alan null'dır.
 *
 * @param nationalIdLast4 TC kimlik numarasının son 4 hanesi
 * @param birthDate       doğum tarihi (yılıyla birlikte yazılmış olmalı)
 */
public record IdentityClaim(String nationalIdLast4, LocalDate birthDate) {

    public boolean complete() {
        return nationalIdLast4 != null && birthDate != null;
    }
}
