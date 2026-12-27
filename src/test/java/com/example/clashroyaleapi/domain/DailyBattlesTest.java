package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 対戦履歴は新しい順。各テストの List.of の先頭が一番新しい対戦。 */
class DailyBattlesTest {

    @Test
    void 勝敗と増減を古い順に並べる() {
        DailyBattles daily = from(
                battle("20261227T030000.000Z", "pathOfLegend", null, 0, 1, -21),
                battle("20261227T020000.000Z", "riverRacePvP", null, 1, 1, null),
                battle("20261227T010000.000Z", "PvP", null, 3, 0, 30));

        assertEquals(new DailyBattles(at("2026-12-27T01:00:00Z"), at("2026-12-27T03:00:00Z"), List.of(
                new DailyBattles.Battle(at("2026-12-27T01:00:00Z"), BattleResult.WIN,
                        new TrophyChange(TrophyChange.Kind.TROPHIES, 30)),
                new DailyBattles.Battle(at("2026-12-27T02:00:00Z"), BattleResult.DRAW, null),
                new DailyBattles.Battle(at("2026-12-27T03:00:00Z"), BattleResult.LOSE,
                        new TrophyChange(TrophyChange.Kind.RATING, -21)))), daily);
    }

    @Test
    void フレンドバトルは数えないが次に開いたときの続きの位置には入れる() {
        DailyBattles daily = from(
                battle("20261227T030000.000Z", "clanMate", null, 0, 1, null),
                battle("20261227T020000.000Z", "PvP", null, 1, 0, 30),
                battle("20261227T010000.000Z", "friendly", null, 1, 0, null));

        assertEquals(at("2026-12-27T01:00:00Z"), daily.logFrom());
        assertEquals(at("2026-12-27T03:00:00Z"), daily.playedTo());
        assertEquals(1, daily.battles().size());
    }

    @Test
    void 船の防衛は数えず続きの位置にも入れない() {
        DailyBattles daily = from(
                battle("20261227T030000.000Z", "boatBattle", "defender", 0, 1, null),
                battle("20261227T020000.000Z", "boatBattle", "attacker", 1, 0, null),
                battle("20261227T010000.000Z", "boatBattle", "defender", 0, 1, null));

        assertEquals(at("2026-12-27T01:00:00Z"), daily.logFrom());
        assertEquals(at("2026-12-27T02:00:00Z"), daily.playedTo());
        assertEquals(1, daily.battles().size());
    }

    /** 初めて開いた人には、日ごとの合計が、同じ画面の戦績サマリーと同じ対戦から出る。 */
    @Test
    void 数える対戦は戦績サマリーと同じ() {
        List<BattleLogEntry> battleLog = List.of(
                battle("20261227T060000.000Z", "PvP", null, 3, 0, 30),
                battle("20261227T050000.000Z", "friendly", null, 3, 0, null),
                battle("20261227T040000.000Z", "2v2", null, 0, 1, null),
                battle("20261227T030000.000Z", "boatBattle", "defender", 0, 1, null),
                battle("20261227T020000.000Z", "trail", null, 1, 1, 1),
                battle("20261227T010000.000Z", "pathOfLegend", null, 1, 0, 25));

        PlayerBattleStats stats = PlayerBattleStats.from(battleLog);
        List<BattleResult> results = DailyBattles.from(battleLog, "#ME").orElseThrow().battles().stream()
                .map(DailyBattles.Battle::result).toList();

        assertEquals(stats.total(), results.size());
        assertEquals(stats.wins(), results.stream().filter(r -> r == BattleResult.WIN).count());
        assertEquals(stats.losses(), results.stream().filter(r -> r == BattleResult.LOSE).count());
    }

    @Test
    void 本人の対戦が無い履歴と読めない対戦は飛ばす() {
        assertTrue(DailyBattles.from(List.of(), "#ME").isEmpty());
        assertTrue(DailyBattles.from(List.of(battle("20261227T030000.000Z", "boatBattle", "defender", 0, 1, null)), "#ME")
                .isEmpty());
        assertTrue(DailyBattles.from(List.of(battle("unknown", "PvP", null, 1, 0, 30),
                new BattleLogEntry("PvP", "20261227T030000.000Z", null, List.of(), List.of(), null)), "#ME").isEmpty());
    }

    private static DailyBattles from(BattleLogEntry... battleLog) {
        return DailyBattles.from(List.of(battleLog), "me").orElseThrow();
    }

    private static Instant at(String iso) {
        return Instant.parse(iso);
    }

    private static BattleLogEntry battle(String time, String type, String boatBattleSide, int self, int opponent,
            Integer trophyChange) {
        return new BattleLogEntry(type, time, null,
                List.of(new BattleLogEntry.Participant("#ME", "Me", self, List.of(), List.of(), trophyChange)),
                List.of(new BattleLogEntry.Participant("#OPP", "Opp", opponent, List.of(), List.of(),
                        trophyChange == null ? null : -trophyChange)), boatBattleSide);
    }
}
