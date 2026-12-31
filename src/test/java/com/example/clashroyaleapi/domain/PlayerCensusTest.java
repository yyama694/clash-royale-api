package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerCensusTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 1);

    @Test
    void 標本の人数を見つけているクランの数まで引き伸ばす() {
        PlayerCensus census = PlayerCensus.of(List.of(
                sample(DAY, 1000, 10, TrophyHistogram.EMPTY.plus(3000).plus(12_000), TrophyHistogram.EMPTY.plus(12_000)),
                sample(DAY.plusDays(1), 2000, 10, TrophyHistogram.EMPTY.plus(4000).plus(9000),
                        TrophyHistogram.EMPTY.plus(9000)))).orElseThrow();

        assertEquals(DAY, census.from());
        assertEquals(DAY.plusDays(1), census.to());
        assertEquals(20, census.clans());
        // 20クランに2人いたので、2,000クランなら200人。クランの数は新しい方の標本のものを使う。
        assertEquals(200, census.activePlayers());
        assertEquals(0.5, census.activeShare());
        assertEquals(50, census.topPercent(12_000));
        assertEquals(25, census.topPercentOfMembers(12_000));
    }

    @Test
    void 標本の日付の順が違っても同じになる() {
        ClanSample first = sample(DAY, 1000, 10, TrophyHistogram.EMPTY.plus(1), TrophyHistogram.EMPTY.plus(1));
        ClanSample second = sample(DAY.plusDays(1), 3000, 10, TrophyHistogram.EMPTY.plus(1), TrophyHistogram.EMPTY.plus(1));

        assertEquals(PlayerCensus.of(List.of(first, second)), PlayerCensus.of(List.of(second, first)));
    }

    @Test
    void 遊んでいる人がいなければ空() {
        assertEquals(Optional.empty(), PlayerCensus.of(List.of()));
        assertEquals(Optional.empty(),
                PlayerCensus.of(List.of(sample(DAY, 1000, 10, TrophyHistogram.EMPTY.plus(1), TrophyHistogram.EMPTY))));
    }

    @Test
    void 上位の割合は0パーセントにならない() {
        TrophyHistogram many = TrophyHistogram.of(1000).plus(14_000);

        assertEquals(1, PlayerCensus.of(List.of(sample(DAY, 1, 1, many, many))).orElseThrow().topPercent(14_000));
    }

    @Test
    void 誤差はクランごとの人数のばらつきから出す() {
        // 100クランのうち半分が10人ずつ、残りが0人。平均5人、標準偏差5人。
        PlayerCensus census = new PlayerCensus(DAY, DAY, 1000, 100, 0, 0, 50 * 100,
                TrophyHistogram.of(500), TrophyHistogram.of(500));

        assertEquals(5000, census.activePlayers());
        assertEquals(Math.round(1000 * 1.96 * 5 / 10), census.activePlayersMargin());
        assertTrue(census.activePlayersMargin() < census.activePlayers());
    }

    private static ClanSample sample(LocalDate date, long knownClans, int clans, TrophyHistogram members,
            TrophyHistogram active) {
        return new ClanSample(date, knownClans, clans, 0, active.total(), active.total(), members, active);
    }
}
