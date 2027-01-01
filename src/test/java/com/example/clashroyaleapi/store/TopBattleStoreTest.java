package com.example.clashroyaleapi.store;

import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.TopBattle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopBattleStoreTest {

    @TempDir
    Path dir;

    private static TopBattle battle(String time, String firstTag) {
        return new TopBattle(Instant.parse(time),
                new TopBattle.Side(firstTag, List.of(26000000, 26000001), 1, 2.35,
                        List.of(CardForm.EVOLUTION, CardForm.HERO), 159000000),
                new TopBattle.Side("#ZZZ", List.of(28000000), 0, 0.0, List.of(CardForm.NORMAL), null));
    }

    @Test
    void 対戦の日付ごとのファイルに分けて書き_同じ対戦は1つにまとめる() throws IOException {
        TopBattleStore store = new TopBattleStore(dir.resolve("top-battles"));
        TopBattle first = battle("2026-10-16T23:59:59Z", "#A");
        TopBattle second = battle("2026-10-17T00:00:00Z", "#A");

        store.add(List.of(first, second));
        store.add(List.of(second, battle("2026-10-17T05:00:00Z", "#B")));

        assertTrue(Files.exists(dir.resolve("top-battles/2026-10-16.tsv")));
        assertEquals(2, Files.readAllLines(dir.resolve("top-battles/2026-10-17.tsv")).size());
        assertEquals(List.of(first, second, battle("2026-10-17T05:00:00Z", "#B")),
                store.readSince(Instant.parse("2026-10-16T00:00:00Z")));
    }

    @Test
    void その日の対戦だけを読める() throws IOException {
        TopBattleStore store = new TopBattleStore(dir);
        TopBattle first = battle("2026-10-16T23:59:59Z", "#A");
        store.add(List.of(first, battle("2026-10-17T00:00:00Z", "#A")));

        assertEquals(List.of(first), store.readDay(LocalDate.of(2026, 10, 16)));
        assertEquals(List.of(), store.readDay(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void 形とタワーユニットの無い前の形式の行も読め_集め直した対戦で置き換わる() throws IOException {
        Files.writeString(dir.resolve("2026-10-17.tsv"),
                "2026-10-17T05:00:00Z\t#A\t26000000,26000001\t1\t2.35\t#ZZZ\t28000000\t0\t0.0\n");
        TopBattleStore store = new TopBattleStore(dir);

        assertEquals(List.of(new TopBattle(Instant.parse("2026-10-17T05:00:00Z"),
                        new TopBattle.Side("#A", List.of(26000000, 26000001), 1, 2.35),
                        new TopBattle.Side("#ZZZ", List.of(28000000), 0, 0.0))),
                store.readDay(LocalDate.of(2026, 10, 17)));

        store.add(List.of(battle("2026-10-17T05:00:00Z", "#A")));

        assertEquals(List.of(battle("2026-10-17T05:00:00Z", "#A")), store.readDay(LocalDate.of(2026, 10, 17)));
    }

    @Test
    void その時刻より前の対戦は読まない() throws IOException {
        TopBattleStore store = new TopBattleStore(dir);
        store.add(List.of(battle("2026-10-10T12:00:00Z", "#A"), battle("2026-10-17T11:00:00Z", "#A"),
                battle("2026-10-17T13:00:00Z", "#A")));

        assertEquals(List.of(battle("2026-10-17T13:00:00Z", "#A")),
                store.readSince(Instant.parse("2026-10-17T12:00:00Z")));
    }

    @Test
    void 読めない行と関係ないファイルは飛ばす() throws IOException {
        TopBattleStore store = new TopBattleStore(dir);
        store.add(List.of(battle("2026-10-17T13:00:00Z", "#A")));
        Files.writeString(dir.resolve("2026-10-17.tsv"), "broken\n", StandardOpenOption.APPEND);
        Files.writeString(dir.resolve("notes.txt"), "memo");

        assertEquals(List.of(battle("2026-10-17T13:00:00Z", "#A")),
                store.readSince(Instant.parse("2026-10-01T00:00:00Z")));
    }

    @Test
    void まだ何も無ければ空() throws IOException {
        assertTrue(new TopBattleStore(dir.resolve("none")).readSince(Instant.EPOCH).isEmpty());
    }
}
