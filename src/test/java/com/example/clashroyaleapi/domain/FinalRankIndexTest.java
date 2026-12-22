package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinalRankIndexTest {

    private static final YearMonth MARCH = YearMonth.of(2024, 3);
    private static final YearMonth APRIL = YearMonth.of(2024, 4);

    private static FinalRankIndex.Standing standing(String tag, int rank) {
        return new FinalRankIndex.Standing(tag, rank);
    }

    @Test
    void 複数のシーズンに入った人は一番良い最終順位とそのシーズンを引ける() {
        FinalRankIndex index = FinalRankIndex.EMPTY.with(Map.of(
                MARCH, List.of(standing("#A", 10), standing("#B", 3)),
                APRIL, List.of(standing("#A", 4), standing("#B", 300))));

        assertEquals(Optional.of(new FinalRankIndex.Best(4, APRIL)), index.best("#A"));
        assertEquals(Optional.of(new FinalRankIndex.Best(3, MARCH)), index.best("#B"));
        assertEquals(Optional.empty(), index.best("#C"));
        assertEquals(2, index.players());
    }

    @Test
    void 同じ順位なら新しいシーズンを採り_タグの書き方の違いを吸収する() {
        FinalRankIndex index = FinalRankIndex.EMPTY.with(Map.of(
                MARCH, List.of(standing("#ABO", 7)),
                APRIL, List.of(standing("ab0", 7))));

        assertEquals(Optional.of(new FinalRankIndex.Best(7, APRIL)), index.best("#AB0"));
    }

    @Test
    void シーズンを足すと前の索引は変えずに新しい索引を作る() {
        FinalRankIndex march = FinalRankIndex.EMPTY.with(Map.of(MARCH, List.of(standing("#A", 10))));
        FinalRankIndex both = march.with(Map.of(APRIL, List.of(standing("#A", 2), standing("#B", 5))));

        assertTrue(both.contains(MARCH));
        assertTrue(both.contains(APRIL));
        assertFalse(march.contains(APRIL));
        assertEquals(Optional.of(new FinalRankIndex.Best(10, MARCH)), march.best("#A"));
        assertEquals(Optional.of(new FinalRankIndex.Best(2, APRIL)), both.best("#A"));
    }
}
