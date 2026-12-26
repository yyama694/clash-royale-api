package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.domain.RankingSnapshot;
import com.example.clashroyaleapi.store.RankingSnapshotStore;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingHistoryServiceTest {

    @TempDir
    Path dir;

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-10-07T12:00:00Z"), ZoneOffset.UTC);

    private static RankingSnapshot snapshot(String at, String season, String leader, int rating) {
        return new RankingSnapshot(Instant.parse(at), season, List.of(
                new RankingSnapshot.Entry(1, "#" + leader, leader, rating),
                new RankingSnapshot.Entry(2, "#Z", "Z", 2000)));
    }

    /** 1000人そろった記録(n位のタグは #Pn)。 */
    private static RankingSnapshot full(String at, String season) {
        List<RankingSnapshot.Entry> entries = new ArrayList<>();
        for (int rank = 1; rank <= 1000; rank++) {
            entries.add(new RankingSnapshot.Entry(rank, "#P" + rank, "P" + rank, 3000 - rank));
        }
        return new RankingSnapshot(Instant.parse(at), season, entries);
    }

    private RankingHistoryService serviceWith(RankingSnapshot... snapshots) throws IOException {
        RankingSnapshotStore store = new RankingSnapshotStore(dir);
        for (RankingSnapshot snapshot : snapshots) {
            store.write(snapshot);
        }
        return new RankingHistoryService(store, NOW);
    }

    @Test
    void まだ記録が無ければ最新の動きは空() throws IOException {
        assertEquals(Optional.empty(), serviceWith().latest());
    }

    @Test
    void 最新の記録そのものを返し_記録が無ければ空() throws IOException {
        assertEquals(Optional.empty(), serviceWith().latestSnapshot());

        RankingHistoryService service = serviceWith(
                snapshot("2026-10-06T11:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T11:45:00Z", "2026-09", "B", 2990));
        service.record(snapshot("2026-10-07T12:00:00Z", "2026-09", "C", 3000));

        RankingSnapshot latest = service.latestSnapshot().orElseThrow();
        assertEquals(Instant.parse("2026-10-07T12:00:00Z"), latest.takenAt());
        assertEquals("#C", latest.entries().getFirst().tag());
    }

    @Test
    void 今の世界順位は最新の記録から作る() throws IOException {
        assertEquals(Map.of(), serviceWith().currentWorldRanks());

        assertEquals(Map.of("#B", 1, "#Z", 2), serviceWith(
                snapshot("2026-10-06T11:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T11:00:00Z", "2026-09", "B", 2990)).currentWorldRanks());
    }

    @Test
    void 記録が1時間より前で止まっていれば今の世界順位は空() throws IOException {
        assertEquals(Map.of(), serviceWith(snapshot("2026-10-07T10:59:00Z", "2026-09", "B", 2990)).currentWorldRanks());
    }

    @Test
    void 最新の記録を24時間前以降で最も古い同じシーズンの記録と比べる() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-06T11:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-06T12:30:00Z", "2026-09", "A", 2910),
                snapshot("2026-10-06T18:00:00Z", "2026-09", "B", 2950),
                snapshot("2026-10-07T11:45:00Z", "2026-09", "B", 2990));

        RankingHistoryService.Report report = service.latest().orElseThrow();

        assertEquals(Instant.parse("2026-10-07T11:45:00Z"), report.movements().after().takenAt());
        assertEquals(Instant.parse("2026-10-06T12:30:00Z"), report.movements().before().takenAt());
        assertEquals(1, report.leaderChanges().size());
        assertEquals(Instant.parse("2026-10-06T18:00:00Z"), report.reign().since());
        assertNull(report.day());
    }

    @Test
    void 前のシーズンの記録とは比べない() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-05T08:45:00Z", "2026-08", "A", 3500),
                snapshot("2026-10-06T09:00:00Z", "2026-09", "B", 2100));

        RankingHistoryService.Report report = service.latest().orElseThrow();

        assertNull(report.movements().before());
        assertEquals(List.of(), report.leaderChanges());
    }

    @Test
    void 新しい記録を足すと最新の動きに反映される() throws IOException {
        RankingHistoryService service = serviceWith(snapshot("2026-10-07T11:00:00Z", "2026-09", "A", 2900));

        service.record(snapshot("2026-10-07T11:15:00Z", "2026-09", "B", 2950));

        RankingHistoryService.Report report = service.latest().orElseThrow();
        assertEquals("B", report.movements().after().leader().orElseThrow().name());
        assertEquals(Instant.parse("2026-10-07T11:00:00Z"), report.movements().before().takenAt());
    }

    @Test
    void 最新の記録が1時間より古ければ記録が止まっているとみなす() throws IOException {
        RankingHistoryService stopped = serviceWith(snapshot("2026-10-07T10:46:00Z", "2026-09", "A", 2900));
        assertTrue(stopped.isStale(stopped.latest().orElseThrow()));

        RankingHistoryService running = serviceWith(snapshot("2026-10-07T11:46:00Z", "2026-09", "A", 2900));
        assertFalse(running.isStale(running.latest().orElseThrow()));
    }

    @Test
    void 日ごとの動きは記録が止まっているとはみなさない() throws IOException {
        RankingHistoryService service = serviceWith(snapshot("2026-10-05T10:00:00Z", "2026-09", "A", 2900));

        assertFalse(service.isStale(service.day(LocalDate.parse("2026-10-05")).orElseThrow()));
    }

    @Test
    void その日の動きは前の日の最後の記録とその日の最後の記録を比べる() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-05T23:46:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-06T00:01:00Z", "2026-09", "B", 2905),
                snapshot("2026-10-06T23:46:00Z", "2026-09", "B", 2950),
                snapshot("2026-10-07T00:01:00Z", "2026-09", "C", 2960));

        RankingHistoryService.Report report = service.day(LocalDate.parse("2026-10-06")).orElseThrow();

        assertEquals(Instant.parse("2026-10-05T23:46:00Z"), report.movements().before().takenAt());
        assertEquals(Instant.parse("2026-10-06T23:46:00Z"), report.movements().after().takenAt());
        assertEquals(1, report.leaderChanges().size());
        assertEquals("B", report.leaderChanges().getFirst().leader().name());
        assertEquals(LocalDate.parse("2026-10-06"), report.day());
    }

    @Test
    void 前の日の記録が無ければその日の最初の記録と比べる() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-06T09:01:00Z", "2026-09", "A", 2100),
                snapshot("2026-10-06T23:46:00Z", "2026-09", "A", 2400));

        RankingHistoryService.Report report = service.day(LocalDate.parse("2026-10-06")).orElseThrow();

        assertEquals(Instant.parse("2026-10-06T09:01:00Z"), report.movements().before().takenAt());
    }

    @Test
    void 二十四時間の変化は最新の動きと同じ記録と比べる() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-06T11:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-06T12:30:00Z", "2026-09", "A", 2910),
                snapshot("2026-10-07T11:45:00Z", "2026-09", "B", 2990));

        assertEquals(Instant.parse("2026-10-06T12:30:00Z"), service.dayAgoSnapshot().orElseThrow().takenAt());
    }

    @Test
    void 記録が止まっていれば二十四時間の変化は比べない() throws IOException {
        RankingHistoryService stopped = serviceWith(
                snapshot("2026-10-06T12:30:00Z", "2026-09", "A", 2910),
                snapshot("2026-10-07T10:00:00Z", "2026-09", "B", 2990));
        assertEquals(Optional.empty(), stopped.dayAgoSnapshot());
    }

    @Test
    void 終わっていない日と記録の無い日は空() throws IOException {
        RankingHistoryService service = serviceWith(snapshot("2026-10-07T00:01:00Z", "2026-09", "A", 2900));

        assertEquals(Optional.empty(), service.day(LocalDate.parse("2026-10-07")));
        assertEquals(Optional.empty(), service.day(LocalDate.parse("2026-10-04")));
    }

    @Test
    void 記録のある終わった日を新しい順に返す() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-05T10:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-06T10:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-06T11:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T10:00:00Z", "2026-09", "A", 2900));

        assertEquals(List.of(LocalDate.parse("2026-10-06"), LocalDate.parse("2026-10-05")), service.archiveDays());
        assertFalse(service.archiveDays().contains(LocalDate.parse("2026-10-07")));
    }

    @Test
    void 今シーズンの順位の推移は1時間に1つの記録で作り_前のシーズンの記録は使わない() throws IOException {
        RankingHistoryService service = serviceWith(
                snapshot("2026-10-05T08:45:00Z", "2026-08", "A", 3500),
                snapshot("2026-10-07T10:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T10:45:00Z", "2026-09", "B", 2950),
                snapshot("2026-10-07T11:00:00Z", "2026-09", "A", 2990));

        assertEquals(List.of(Instant.parse("2026-10-07T10:45:00Z"), Instant.parse("2026-10-07T11:00:00Z")),
                service.seasonHistory("#Z").orElseThrow().points().stream().map(point -> point.at()).toList());
        assertEquals(Optional.empty(), service.seasonHistory("#A"));

        service.record(snapshot("2026-10-07T12:00:00Z", "2026-09", "A", 3000));
        assertEquals(List.of(1, 1),
                service.seasonHistory("#A").orElseThrow().points().stream().map(point -> point.rank()).toList());
    }

    @Test
    void 記録が止まっていれば順位の推移は空() throws IOException {
        RankingHistoryService stopped = serviceWith(
                snapshot("2026-10-07T09:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T10:45:00Z", "2026-09", "A", 2950));

        assertEquals(Optional.empty(), stopped.seasonHistory("#A"));
    }

    @Test
    void 今シーズンの最高順位をタグで引ける() throws IOException {
        RankingHistoryService running = serviceWith(full("2026-10-07T11:45:00Z", "2026-09"));

        assertEquals(1, running.seasonBestRanks().get("#P1"));
        assertEquals(1000, running.seasonBestRanks().get("#P1000"));
    }

    /** 1000人そろった記録で、1位だけを leader に替えたもの。 */
    private static RankingSnapshot fullLedBy(String at, String season, String leader) {
        List<RankingSnapshot.Entry> entries = new ArrayList<>(full(at, season).entries());
        entries.set(0, new RankingSnapshot.Entry(1, "#" + leader, leader, 3000));
        return new RankingSnapshot(Instant.parse(at), season, entries);
    }

    @Test
    void 起動の後にすべての記録を読み直すと_間の記録でだけ届いた最高順位も分かる() throws IOException {
        RankingHistoryService service = serviceWith(
                fullLedBy("2026-10-05T08:46:00Z", "2026-08", "OLD"),
                full("2026-10-07T09:46:00Z", "2026-09"),
                fullLedBy("2026-10-07T10:16:00Z", "2026-09", "P500"),
                full("2026-10-07T10:46:00Z", "2026-09"),
                full("2026-10-07T11:46:00Z", "2026-09"));
        assertEquals(500, service.seasonBestRanks().get("#P500"));

        service.loadEveryRecord();

        assertEquals(1, service.seasonBestRanks().get("#P500"));
        assertNull(service.seasonBestRanks().get("#OLD"));
        assertEquals(List.of(500, 1, 500, 500),
                service.seasonHistory("#P500").orElseThrow().points().stream().map(point -> point.rank()).toList());
    }

    @Test
    void 読み直しの後に足した記録も数える() throws IOException {
        RankingHistoryService service = serviceWith(full("2026-10-07T11:01:00Z", "2026-09"));
        service.loadEveryRecord();
        service.record(fullLedBy("2026-10-07T11:16:00Z", "2026-09", "P500"));
        service.record(full("2026-10-07T11:46:00Z", "2026-09"));

        assertEquals(1, service.seasonBestRanks().get("#P500"));
    }

    @Test
    void 記録が止まっていれば今シーズンの最高順位は空() throws IOException {
        RankingHistoryService stopped = serviceWith(full("2026-10-07T10:45:00Z", "2026-09"));

        assertEquals(Map.of(), stopped.seasonBestRanks());
    }

    @Test
    void シーズンが変わったばかりなら順位の推移は空() throws IOException {
        RankingHistoryService running = serviceWith(
                snapshot("2026-10-07T10:00:00Z", "2026-09", "A", 2900),
                snapshot("2026-10-07T11:45:00Z", "2026-09", "A", 2950));
        assertEquals(2, running.seasonHistory("#A").orElseThrow().points().size());
        running.record(snapshot("2026-10-07T12:00:00Z", "2026-10", "A", 2000));
        assertEquals(Optional.empty(), running.seasonHistory("#A"));
    }
}
