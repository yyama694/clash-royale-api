package com.example.clashroyaleapi.web;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatedPagesTest {

    @Test
    void URLの日付と月を読み_読めなければ404にする() {
        assertEquals(LocalDate.of(2026, 11, 30), DatedPages.day("2026-11-30"));
        assertEquals(YearMonth.of(2026, 11), DatedPages.month("2026-11"));
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> DatedPages.day("2026-11"))
                .getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> DatedPages.month("latest"))
                .getStatusCode().value());
    }

    @Test
    void 新しい順の一覧で前後の回を選ぶ() {
        List<YearMonth> newestFirst = List.of(YearMonth.of(2026, 11), YearMonth.of(2026, 9), YearMonth.of(2026, 8));

        assertEquals(Optional.of(YearMonth.of(2026, 8)), DatedPages.previous(newestFirst, YearMonth.of(2026, 9)));
        assertEquals(Optional.of(YearMonth.of(2026, 11)), DatedPages.next(newestFirst, YearMonth.of(2026, 9)));
        // 一覧に無い回(記録の抜けた月)からも、いちばん近い前後へ進める
        assertEquals(Optional.of(YearMonth.of(2026, 9)), DatedPages.previous(newestFirst, YearMonth.of(2026, 10)));
        assertEquals(Optional.of(YearMonth.of(2026, 11)), DatedPages.next(newestFirst, YearMonth.of(2026, 10)));
        assertEquals(Optional.empty(), DatedPages.next(newestFirst, YearMonth.of(2026, 11)));
        assertEquals(Optional.empty(), DatedPages.previous(newestFirst, YearMonth.of(2026, 8)));
    }
}
