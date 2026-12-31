package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.PlayerCensus;
import com.example.clashroyaleapi.domain.TrophyHistogram;
import com.example.clashroyaleapi.store.ClanSampleStore;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerCensusServiceTest {

    /** 2027-01-04は月曜。 */
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);

    @TempDir
    Path dir;

    @Test
    void 標本がまだ無ければ空() {
        PlayerCensusService service = new PlayerCensusService(new ClanSampleStore(dir));

        assertEquals(Optional.empty(), service.latestDate());
        assertEquals(Optional.empty(), service.latest());
        assertEquals(List.of(), service.weeks());
    }

    @Test
    void 直近の1週間分だけを合わせる() {
        PlayerCensusService service = new PlayerCensusService(new ClanSampleStore(dir));
        service.publish(sample(MONDAY.minusDays(1)));
        service.publish(sample(MONDAY));
        service.publish(sample(MONDAY.plusDays(6)));

        PlayerCensus latest = service.latest().orElseThrow();

        assertEquals(Optional.of(MONDAY.plusDays(6)), service.latestDate());
        assertEquals(MONDAY, latest.from());
        assertEquals(MONDAY.plusDays(6), latest.to());
        assertEquals(20, latest.clans());
    }

    @Test
    void 週は月曜から日曜までで新しい順に並べる() {
        PlayerCensusService service = new PlayerCensusService(new ClanSampleStore(dir));
        service.publish(sample(MONDAY.minusDays(3)));
        service.publish(sample(MONDAY.minusDays(1)));
        service.publish(sample(MONDAY));

        List<PlayerCensus> weeks = service.weeks();

        assertEquals(List.of(MONDAY, MONDAY.minusDays(3)), weeks.stream().map(PlayerCensus::from).toList());
        assertEquals(List.of(MONDAY, MONDAY.minusDays(1)), weeks.stream().map(PlayerCensus::to).toList());
    }

    @Test
    void 標本は残り起動し直しても使える() {
        new PlayerCensusService(new ClanSampleStore(dir)).publish(sample(MONDAY));

        PlayerCensusService restarted = new PlayerCensusService(new ClanSampleStore(dir));

        assertEquals(Optional.of(MONDAY), restarted.latestDate());
        assertEquals(100, restarted.latest().orElseThrow().activePlayers());
    }

    private static ClanSample sample(LocalDate date) {
        TrophyHistogram players = TrophyHistogram.EMPTY.plus(12_000);
        return new ClanSample(date, 1000, 10, 1, 1, 1, players, players);
    }
}
