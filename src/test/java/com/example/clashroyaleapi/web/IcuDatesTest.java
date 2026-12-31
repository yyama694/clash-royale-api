package com.example.clashroyaleapi.web;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IcuDatesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

    @Test
    void 期間は同じ年と月をまとめ1日だけならその日だけにする() {
        assertEquals("2026年12月28日～31日", period(DAY, DAY.plusDays(3), "yMMMd", Locale.JAPANESE));
        assertEquals("12月28日", period(DAY, DAY, "MMMd", Locale.JAPANESE));
        assertEquals("12月21日～27日", period(DAY.minusDays(7), DAY.minusDays(1), "MMMd", Locale.JAPANESE));
        // 年をまたぐ週は、項目に年を入れていなくても年が付く。
        assertEquals("2026年12月28日～2027年1月3日", period(DAY, DAY.plusDays(6), "MMMd", Locale.JAPANESE));
        assertEquals("Dec 28 – 31, 2026", period(DAY, DAY.plusDays(3), "yMMMd", Locale.ENGLISH));
    }

    /** ICUは、範囲の記号の前後に幅の狭い空白(U+2009など)を使う。見た目だけの違いなので、ふつうの空白にそろえて比べる。 */
    private static String period(LocalDate from, LocalDate to, String skeleton, Locale locale) {
        return IcuDates.period(from, to, skeleton, locale).replaceAll("\\p{Zs}", " ");
    }
}
