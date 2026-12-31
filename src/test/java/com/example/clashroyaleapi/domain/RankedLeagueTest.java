package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankedLeagueTest {

    @Test
    void 今の7段階の番号だけを受け付ける() {
        assertEquals(OptionalInt.of(1), RankedLeague.of(1));
        assertEquals(OptionalInt.of(7), RankedLeague.of(7));
        assertEquals(OptionalInt.empty(), RankedLeague.of(0));
        assertEquals(OptionalInt.empty(), RankedLeague.of(8));
        assertEquals(OptionalInt.empty(), RankedLeague.of(null));
    }

    @Test
    void 今シーズンのマスターIはランク戦に入れるトロフィーの人だけ() {
        Instant december = Instant.parse("2026-12-31T00:00:00Z");
        assertEquals(OptionalInt.of(1), RankedLeague.currentOf(1, 13000, december));
        assertEquals(OptionalInt.empty(), RankedLeague.currentOf(1, 12999, december));
        assertEquals(OptionalInt.of(2), RankedLeague.currentOf(2, 9000, december));
    }

    @Test
    void ランク戦に入れるトロフィーはシーズンの切り替わりで変わり_次に変わるまで続く() {
        Instant beforeSwitch = Instant.parse("2027-01-04T08:59:59Z");
        Instant afterSwitch = Instant.parse("2027-01-04T09:00:00Z");
        Instant nextSeason = Instant.parse("2027-02-10T00:00:00Z");
        assertEquals(OptionalInt.of(1), RankedLeague.currentOf(1, 13499, beforeSwitch));
        assertEquals(OptionalInt.empty(), RankedLeague.currentOf(1, 13499, afterSwitch));
        assertEquals(OptionalInt.of(1), RankedLeague.currentOf(1, 13500, afterSwitch));
        assertEquals(OptionalInt.empty(), RankedLeague.currentOf(1, 13499, nextSeason));
    }
}
