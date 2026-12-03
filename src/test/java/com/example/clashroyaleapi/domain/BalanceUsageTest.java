package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BalanceUsageTest {

    private static final BalanceUpdate UPDATE = BalanceUpdate.parse(List.of(
            "update\t2026-10-19\thttps://example.com",
            "change\tMinion Giant\tnormal\tnerf\tdamage\t168\t153\t-9",
            "change\tRune Giant\tnormal\tnerf\tdamage\t1\t2\t3",
            "change\tSkeleton Barrel\tevolution\trework\tdeathDamage\t192\t163\t-15",
            "change\tVoid\tnormal\tbuff\tdamage\t296\t307\t3")).getFirst();

    private static BalanceSnapshot snapshot(String time, Map<String, Double> percents) {
        Instant at = Instant.parse(time);
        return new BalanceSnapshot(LocalDate.ofInstant(at, ZoneOffset.UTC), at, 1000,
                (card, form) -> Optional.ofNullable(percents.get(card + "/" + form)));
    }

    @Test
    void 調整前から日数ごとの集計と今までを並べ_今と同じ集計の日は今だけにする() {
        BalanceSnapshot before = snapshot("2026-10-18T12:00:00Z", Map.of("Minion Giant/NORMAL", 12.6));
        BalanceSnapshot day1 = snapshot("2026-10-20T07:00:00Z", Map.of("Minion Giant/NORMAL", 7.6));
        BalanceSnapshot day3 = snapshot("2026-10-22T07:00:00Z", Map.of("Minion Giant/NORMAL", 7.0));

        BalanceUsage usage = BalanceUsage.of(UPDATE, before, Map.of(1, day1, 3, day3), day3, Map.of());

        BalanceUsage.Series series = usage.of("Minion Giant", CardForm.NORMAL);
        assertEquals(12.6, series.before());
        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.DAYS_AFTER, 1, 7.6),
                new BalanceUsage.Point(BalanceUsage.PointKind.NOW, 0, 7.0)), series.after());
        assertEquals(-5.6, series.delta());
    }

    @Test
    void 後の調整でまた変わったカードは次の調整の前の集計で止め_その後の日数の集計は出さない() {
        BalanceSnapshot before = snapshot("2026-10-18T12:00:00Z", Map.of("Minion Giant/NORMAL", 12.6));
        BalanceSnapshot day1 = snapshot("2026-10-20T07:00:00Z", Map.of("Minion Giant/NORMAL", 7.6));
        BalanceSnapshot day7 = snapshot("2026-10-26T07:00:00Z", Map.of("Minion Giant/NORMAL", 3.0));
        BalanceSnapshot lastBeforeNext = snapshot("2026-10-21T07:00:00Z", Map.of("Minion Giant/NORMAL", 7.2));
        BalanceSnapshot latest = snapshot("2026-10-30T07:00:00Z", Map.of("Minion Giant/NORMAL", 1.0));
        Map<String, BalanceUsage.Next> nexts = Map.of("Minion Giant",
                new BalanceUsage.Next(Instant.parse("2026-10-22T00:00:00Z"), lastBeforeNext));

        BalanceUsage usage = BalanceUsage.of(UPDATE, before, Map.of(1, day1, 7, day7), latest, nexts);

        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.DAYS_AFTER, 1, 7.6),
                        new BalanceUsage.Point(BalanceUsage.PointKind.BEFORE_NEXT, 0, 7.2)),
                usage.of("Minion Giant", CardForm.NORMAL).after());
    }

    @Test
    void 調整前の記録が無ければ差は出さず_調整後の集計が無ければ何も出さない() {
        BalanceSnapshot latest = snapshot("2026-10-20T07:00:00Z", Map.of("Minion Giant/NORMAL", 7.6));

        BalanceUsage usage = BalanceUsage.of(UPDATE, null, Map.of(), latest, Map.of());
        assertNull(usage.of("Minion Giant", CardForm.NORMAL).before());
        assertNull(usage.of("Minion Giant", CardForm.NORMAL).delta());

        // 調整の前の集計しか無い(調整の当日に見た)ときは、今の値を出さない。
        BalanceUsage sameDay = BalanceUsage.of(UPDATE, null, Map.of(),
                snapshot("2026-10-18T12:00:00Z", Map.of("Minion Giant/NORMAL", 12.6)), Map.of());
        assertTrue(sameDay.of("Minion Giant", CardForm.NORMAL).after().isEmpty());
    }

    @Test
    void 種類ごとのまとめは平均と変化がいちばん大きいカード_同じなら記事の順で先() {
        BalanceSnapshot before = snapshot("2026-10-18T12:00:00Z", Map.of(
                "Minion Giant/NORMAL", 12.6, "Rune Giant/NORMAL", 4.9, "Void/NORMAL", 1.0,
                "Skeleton Barrel/EVOLUTION", 2.0));
        BalanceSnapshot latest = snapshot("2026-10-20T07:00:00Z", Map.of(
                "Minion Giant/NORMAL", 7.6, "Rune Giant/NORMAL", -0.1, "Void/NORMAL", 1.1,
                "Skeleton Barrel/EVOLUTION", 2.0));

        BalanceUsage usage = BalanceUsage.of(UPDATE, before, Map.of(), latest, Map.of());

        assertEquals(Optional.of(new BalanceUsage.Digest(2, -5.0,
                        new BalanceUsage.Key("Minion Giant", CardForm.NORMAL), -5.0)),
                usage.digest(UPDATE, BalanceUpdate.Kind.NERF));
        assertEquals(Optional.of(new BalanceUsage.Digest(1, 0.1, new BalanceUsage.Key("Void", CardForm.NORMAL), 0.1)),
                usage.digest(UPDATE, BalanceUpdate.Kind.BUFF));
        assertEquals(0.0, usage.digest(UPDATE, BalanceUpdate.Kind.REWORK).orElseThrow().largestDelta());
        assertTrue(usage.digest(UPDATE, BalanceUpdate.Kind.FIX).isEmpty());
    }

    @Test
    void 暫定版は今の使用率だけを出し_まとめは今いちばん使われているカード_同じなら記事の順で先() {
        BalanceUpdate tentative = BalanceUpdate.parse(List.of(
                "tentative\t2026-12-07\thttps://example.com",
                "change\tIce Wizard\thero\tnerf\tsnowmanHitpoints\t266\t81\t-69",
                "change\tFurnace\tnormal\tnerf\tspawnSpeed\t5s\t6s\t20",
                "change\tRoyal Chef\tnormal\tnerf\tcookingTimeAtBattleStart\t7s\t15s\t114",
                "change\tVoid\tnormal\tbuff\tdamage5PlusTargets\t153\t168\t10")).getFirst();
        BalanceSnapshot latest = snapshot("2026-12-03T07:00:00Z", Map.of(
                "Ice Wizard/HERO", 4.12, "Furnace/NORMAL", 4.08, "Void/NORMAL", 9.0));

        BalanceUsage usage = BalanceUsage.current(tentative, latest);

        assertNull(usage.before());
        BalanceUsage.Series iceWizard = usage.of("Ice Wizard", CardForm.HERO);
        assertNull(iceWizard.before());
        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.NOW, 0, 4.12)), iceWizard.after());
        assertTrue(usage.of("Royal Chef", CardForm.NORMAL).after().isEmpty());
        // 4.12% と 4.08% は画面ではどちらも 4.1% なので、記事の順で先のアイスウィザードにする。
        assertEquals(Optional.of(new BalanceUsage.Leader(3, new BalanceUsage.Key("Ice Wizard", CardForm.HERO), 4.1)),
                usage.mostUsed(tentative, BalanceUpdate.Kind.NERF));
        assertEquals(Optional.of(new BalanceUsage.Leader(1, new BalanceUsage.Key("Void", CardForm.NORMAL), 9.0)),
                usage.mostUsed(tentative, BalanceUpdate.Kind.BUFF));
        assertTrue(usage.mostUsed(tentative, BalanceUpdate.Kind.REWORK).isEmpty());
        assertTrue(BalanceUsage.current(tentative, null).mostUsed(tentative, BalanceUpdate.Kind.NERF).isEmpty());
    }
}
