package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrophyHistogramTest {

    private static final TrophyHistogram FOUR = TrophyHistogram.EMPTY.plus(5000).plus(9999).plus(12_000).plus(14_000);

    @Test
    void そのトロフィー以上の人の割合を出す() {
        assertEquals(1.0, FOUR.shareAtOrAbove(5000));
        assertEquals(0.5, FOUR.shareAtOrAbove(10_000));
        assertEquals(0.5, FOUR.shareAtOrAbove(12_000));
        assertEquals(0.25, FOUR.shareAtOrAbove(12_100));
        assertEquals(1.0, FOUR.shareAtOrAbove(0));
    }

    @Test
    void 上限の人は全員が同じ割合になり刻みの中で分けない() {
        assertEquals(0.25, FOUR.shareAtOrAbove(14_000));
        assertEquals(0.25, FOUR.shareAtOrAbove(15_000));
        assertEquals(FOUR.plus(14_000), FOUR.plus(14_500));
    }

    @Test
    void 刻みの途中は均等にいるものとして分ける() {
        TrophyHistogram histogram = TrophyHistogram.EMPTY.plus(10_010).plus(10_090);

        assertEquals(1.0, histogram.shareAtOrAbove(10_000));
        assertEquals(0.75, histogram.shareAtOrAbove(10_025));
    }

    @Test
    void 足し合わせられる() {
        assertEquals(FOUR, TrophyHistogram.EMPTY.plus(5000).plus(12_000)
                .plus(TrophyHistogram.EMPTY.plus(9999).plus(14_000)));
        assertEquals(4, FOUR.total());
        assertEquals(FOUR, TrophyHistogram.of(FOUR.counts()));
    }
}
