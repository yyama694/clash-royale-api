package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BalanceWinRatesTest {

    private static final int CARD = 26000000;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 8);

    private static TopBattle battle(LocalDate day, TopBattle.Side first, TopBattle.Side second) {
        return new TopBattle(day.atStartOfDay().toInstant(ZoneOffset.UTC), first, second);
    }

    /** CARD を片方だけが使った対戦。players 人が battlesEach 戦ずつして、1人 winsEach 勝。 */
    private static List<TopBattle> battles(LocalDate day, int players, int battlesEach, int winsEach) {
        List<TopBattle> battles = new ArrayList<>();
        for (int p = 0; p < players; p++) {
            for (int b = 0; b < battlesEach; b++) {
                battles.add(battle(day, new TopBattle.Side("#P" + p, List.of(CARD, 1), b < winsEach ? 1 : 0, 2.0),
                        new TopBattle.Side("#X", List.of(2, 3), b < winsEach ? 0 : 1, 2.0)));
            }
        }
        return battles;
    }

    private static BalanceWinRates.Tally tally(LocalDate previous, LocalDate next) {
        return new BalanceWinRates.Tally(Map.of(CARD, BalanceWinRates.Periods.of(DATE, previous, next)));
    }

    @Test
    void 実施日を除いて前後7日間ずつにし_同じカードのほかの調整の手前で止める() {
        BalanceWinRates.Periods alone = BalanceWinRates.Periods.of(DATE, null, null);
        assertEquals(new BalanceWinRates.Period(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7)), alone.before());
        assertEquals(new BalanceWinRates.Period(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 15)), alone.after());

        assertEquals(alone, BalanceWinRates.Periods.of(DATE, LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 16)));

        BalanceWinRates.Periods between = BalanceWinRates.Periods.of(DATE, LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 12));
        assertEquals(new BalanceWinRates.Period(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 7)),
                between.before());
        assertEquals(new BalanceWinRates.Period(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 11)),
                between.after());
    }

    @Test
    void 片方のデッキだけに入っていた対戦を_入っていた側から数え_引き分けと期間の外は数えない() {
        BalanceWinRates.Tally tally = tally(null, null);
        LocalDate before = DATE.minusDays(1);
        LocalDate after = DATE.plusDays(1);
        tally.add(before, battles(before, 20, 10, 4));
        tally.add(before, List.of(
                battle(before, new TopBattle.Side("#A", List.of(CARD), 1, 2.0),
                        new TopBattle.Side("#B", List.of(CARD), 0, 2.0)),
                battle(before, new TopBattle.Side("#A", List.of(CARD), 1, 2.0),
                        new TopBattle.Side("#B", List.of(5), 1, 2.0)),
                battle(before, new TopBattle.Side("#A", List.of(4), 1, 2.0),
                        new TopBattle.Side("#B", List.of(5), 0, 2.0))));
        tally.add(DATE, battles(DATE, 20, 10, 0));
        tally.add(DATE.minusDays(8), battles(DATE.minusDays(8), 20, 10, 0));
        tally.add(after, battles(after, 20, 10, 6));

        BalanceWinRates.Change change = tally.result().of(CARD).orElseThrow();

        assertEquals(200, change.before().battles());
        assertEquals(20, change.before().players());
        assertEquals(40.0, change.before().percent(), 1e-9);
        assertEquals(60.0, change.after().percent(), 1e-9);
        assertEquals(20.0, change.delta());
        assertTrue(change.clear());
        assertEquals(7, change.before().days());
    }

    @Test
    void 後の期間の途中なら対戦のある最後の日までの日数にする() {
        BalanceWinRates.Tally tally = tally(null, null);
        tally.add(DATE.minusDays(1), battles(DATE.minusDays(1), 20, 10, 5));
        for (int days = 1; days <= 3; days++) {
            tally.add(DATE.plusDays(days), battles(DATE.plusDays(days), 20, 10, 5));
        }
        tally.add(DATE.plusDays(4), List.of());

        assertEquals(3, tally.result().of(CARD).orElseThrow().after().days());
    }

    @Test
    void 前か後の対戦や人数が足りないカードは出さない() {
        BalanceWinRates.Tally notYet = tally(null, null);
        notYet.add(DATE.minusDays(1), battles(DATE.minusDays(1), 20, 10, 5));
        assertTrue(notYet.result().isEmpty());

        BalanceWinRates.Tally fewBattles = tally(null, null);
        fewBattles.add(DATE.minusDays(1), battles(DATE.minusDays(1), 11, 9, 5));
        fewBattles.add(DATE.plusDays(1), battles(DATE.plusDays(1), 20, 10, 5));
        assertTrue(fewBattles.result().of(CARD).isEmpty());

        BalanceWinRates.Tally fewPlayers = tally(null, null);
        fewPlayers.add(DATE.minusDays(1), battles(DATE.minusDays(1), 9, 20, 10));
        fewPlayers.add(DATE.plusDays(1), battles(DATE.plusDays(1), 20, 10, 5));
        assertTrue(fewPlayers.result().of(CARD).isEmpty());
    }

    @Test
    void 勝つ人と負ける人に分かれているほど_同じ差でもはっきりした差とみなさない() {
        LocalDate before = DATE.minusDays(1);
        LocalDate after = DATE.plusDays(1);

        BalanceWinRates.Tally even = tally(null, null);
        even.add(before, battles(before, 50, 20, 9));
        even.add(after, battles(after, 50, 20, 11));
        assertTrue(even.result().of(CARD).orElseThrow().clear());

        // 全体では上と同じ45%から55%だが、よく勝つ人とほとんど勝てない人に分かれている。
        BalanceWinRates.Tally split = tally(null, null);
        split.add(before, splitBattles(before, 18, 0));
        split.add(after, splitBattles(after, 20, 2));
        BalanceWinRates.Change change = split.result().of(CARD).orElseThrow();
        assertEquals(45.0, change.before().percent(), 1e-9);
        assertEquals(55.0, change.after().percent(), 1e-9);
        assertFalse(change.clear());
    }

    private static List<TopBattle> splitBattles(LocalDate day, int winsOfStrong, int winsOfWeak) {
        List<TopBattle> battles = new ArrayList<>();
        for (int p = 0; p < 50; p++) {
            for (int b = 0; b < 20; b++) {
                boolean won = b < (p % 2 == 0 ? winsOfStrong : winsOfWeak);
                battles.add(battle(day, new TopBattle.Side("#P" + p, List.of(CARD), won ? 1 : 0, 2.0),
                        new TopBattle.Side("#X", List.of(2), won ? 0 : 1, 2.0)));
            }
        }
        return battles;
    }

    @Test
    void タワーユニットは_タワーユニットの分かる対戦から数える() {
        int tower = 159000004;
        BalanceWinRates.Tally tally = new BalanceWinRates.Tally(
                Map.of(tower, BalanceWinRates.Periods.of(DATE, null, null)));
        for (LocalDate day : List.of(DATE.minusDays(1), DATE.plusDays(1))) {
            List<TopBattle> battles = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                battles.add(battle(day,
                        new TopBattle.Side("#P" + i, List.of(1), i % 2, 2.0, List.of(CardForm.NORMAL), tower),
                        new TopBattle.Side("#X", List.of(2), 1 - i % 2, 2.0, List.of(CardForm.NORMAL), 159000000)));
            }
            tally.add(day, battles);
        }

        assertEquals(50.0, tally.result().of(tower).orElseThrow().after().percent(), 1e-9);
    }
}
