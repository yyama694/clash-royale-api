package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.domain.PlayerComparison.Better;
import com.example.clashroyaleapi.domain.PlayerComparison.Side;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlayerComparisonTest {

    private static final Instant NOW = Instant.parse("2027-01-01T06:00:00Z");

    @Test
    void トロフィーと3クラウン勝利数は多いほうを上にし_同じなら差を付けない() {
        Side more = side(player(9001, 10, 10, 501, null));
        Side fewer = side(player(9000, 10, 10, 500, null));

        assertEquals(Better.LEFT, new PlayerComparison(more, fewer).trophies());
        assertEquals(Better.RIGHT, new PlayerComparison(fewer, more).trophies());
        assertEquals(Better.NEITHER, new PlayerComparison(more, more).trophies());
        assertEquals(Better.LEFT, new PlayerComparison(more, fewer).threeCrownWins());
        assertEquals(Better.RIGHT, new PlayerComparison(fewer, more).threeCrownWins());
    }

    @Test
    void ランク戦は成績の無い人を下にし_2人とも無ければ差を付けない() {
        Side ranked = new Side(player(14000, 0, 0, 0, null), new RankedStanding(1, null, null), null, null);
        Side none = side(player(9000, 0, 0, 0, null));

        assertEquals(Better.LEFT, new PlayerComparison(ranked, none).ranked());
        assertEquals(Better.RIGHT, new PlayerComparison(none, ranked).ranked());
        assertEquals(Better.NEITHER, new PlayerComparison(none, none).ranked());
    }

    @Test
    void 直近の勝率は画面に出す整数で比べ_出せない人がいれば差を付けない() {
        Side twoThirds = recent(stats(20, 10));
        Side almostSame = recent(stats(19, 9));
        Side lower = recent(stats(13, 17));

        assertEquals(Better.LEFT, new PlayerComparison(twoThirds, lower).recentWinRate());
        assertEquals(Better.RIGHT, new PlayerComparison(lower, twoThirds).recentWinRate());
        assertEquals(67, twoThirds.recent().winRatePercent());
        assertEquals(68, almostSame.recent().winRatePercent());
        assertEquals(Better.NEITHER, new PlayerComparison(twoThirds, recent(stats(2, 1))).recentWinRate());
        assertEquals(Better.NEITHER, new PlayerComparison(lower, recent(stats(0, 0))).recentWinRate());
        assertEquals(Better.NEITHER, new PlayerComparison(lower, recent(null)).recentWinRate());
    }

    @Test
    void 通算の勝率は小数1桁で比べ_同じ表示になる差には差を付けない() {
        Side higher = side(player(9000, 5613, 4387, 0, null));
        Side sameWhenShown = side(player(9000, 5611, 4389, 0, null));
        Side lower = side(player(9000, 5599, 4401, 0, null));

        assertEquals(OptionalDouble.of(56.1), higher.lifetimeWinRate());
        assertEquals(Better.NEITHER, new PlayerComparison(higher, sameWhenShown).lifetimeWinRate());
        assertEquals(Better.LEFT, new PlayerComparison(higher, lower).lifetimeWinRate());
        assertEquals(Better.RIGHT, new PlayerComparison(lower, higher).lifetimeWinRate());
    }

    @Test
    void 一度も戦っていない人の通算の勝率は空にし_差を付けない() {
        Side noBattles = side(player(0, 0, 0, 0, null));

        assertEquals(OptionalDouble.empty(), noBattles.lifetimeWinRate());
        assertEquals(Better.NEITHER,
                new PlayerComparison(noBattles, side(player(9000, 1, 1, 0, null))).lifetimeWinRate());
    }

    @Test
    void 過去シーズンの最高は順位の数字が小さいほうを上にし_順位の無い人を下にする() {
        Side first = side(player(9000, 0, 0, 0, new PlayerResponse.RankedSeasonResult(10, 3100, 1)));
        Side hundredth = side(player(9000, 0, 0, 0, new PlayerResponse.RankedSeasonResult(10, 2500, 100)));
        Side none = side(player(9000, 0, 0, 0, new PlayerResponse.RankedSeasonResult(4, 0, null)));

        assertEquals(Better.LEFT, new PlayerComparison(first, hundredth).bestRank());
        assertEquals(Better.RIGHT, new PlayerComparison(hundredth, first).bestRank());
        assertNull(none.bestRank());
        assertEquals(Better.RIGHT, new PlayerComparison(none, hundredth).bestRank());
        assertEquals(Better.NEITHER, new PlayerComparison(none, side(player(0, 0, 0, 0, null))).bestRank());
    }

    private static Side side(PlayerResponse player) {
        return Side.of(player, null, NOW);
    }

    private static Side recent(PlayerBattleStats recent) {
        return new Side(player(9000, 0, 0, 0, null), null, recent, null);
    }

    private static PlayerBattleStats stats(int wins, int losses) {
        return new PlayerBattleStats(wins + losses, wins, losses, 0, 0, 0, false, List.of(), List.of());
    }

    private static PlayerResponse player(int trophies, int wins, int losses, int threeCrownWins,
            PlayerResponse.RankedSeasonResult best) {
        return new PlayerResponse("#AAA", "太郎", 10, trophies, trophies, wins, losses, threeCrownWins, null,
                List.of(), List.of(), null, null, best, List.of());
    }
}
