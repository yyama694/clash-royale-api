package com.example.clashroyaleapi.crawler;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.exception.ApiRateLimitException;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.config.ClanSampleProperties;
import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.TrophyHistogram;
import com.example.clashroyaleapi.service.PlayerCensusService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClanSamplerTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);

    @TempDir
    Path clanQueueDir;

    private ClashRoyaleApiClient apiClient;
    private PlayerCensusService censusService;
    private MutableClock clock;
    private ClanSampler sampler;

    @BeforeEach
    void setUp() {
        apiClient = mock(ClashRoyaleApiClient.class);
        censusService = mock(PlayerCensusService.class);
        when(censusService.latestDate()).thenReturn(Optional.empty());
        clock = new MutableClock(Instant.parse("2027-01-10T20:00:00Z"));
        sampler = new ClanSampler(apiClient, censusService, clanQueueDir,
                new ClanSampleProperties(true, Duration.ofSeconds(3), LocalTime.of(20, 0), 1000), clock);
    }

    @Test
    void 見つけたクランのメンバーを数えて全部終わってから渡す() throws IOException {
        found("#AAA", "#BBB");
        when(apiClient.getClanUncached("#AAA")).thenReturn(clan(
                member(14_000, "20270110T190000.000Z"), member(12_050, "20270105T000000.000Z"),
                member(9_000, "20261220T000000.000Z"), member(3_000, "20260101T000000.000Z")));
        when(apiClient.getClanUncached("#BBB")).thenReturn(clan(member(5_000, "20270110T010000.000Z")));

        run(2);
        verify(censusService, never()).publish(any());
        run(1);

        verify(censusService).publish(new ClanSample(TODAY, 2, 2, 2, 4, 2 * 2 + 1,
                TrophyHistogram.EMPTY.plus(14_000).plus(12_000).plus(9_000).plus(3_000).plus(5_000),
                TrophyHistogram.EMPTY.plus(14_000).plus(12_000).plus(5_000)));
    }

    @Test
    void 解散したクランは0人のクランとして数える() throws IOException {
        found("#AAA", "#BBB");
        when(apiClient.getClanUncached("#AAA")).thenThrow(new ResourceNotFoundException("clan #AAA", null));
        when(apiClient.getClanUncached("#BBB")).thenReturn(clan(member(5_000, "20270110T010000.000Z")));

        run(3);

        verify(censusService).publish(new ClanSample(TODAY, 2, 2, 1, 1, 1,
                TrophyHistogram.EMPTY.plus(5_000), TrophyHistogram.EMPTY.plus(5_000)));
    }

    @Test
    void 最終アクセスが分からない人は全員の中にだけ数える() throws IOException {
        found("#AAA");
        when(apiClient.getClanUncached("#AAA")).thenReturn(clan(member(5_000, null)));

        run(2);

        verify(censusService).publish(new ClanSample(TODAY, 1, 1, 0, 0, 0,
                TrophyHistogram.EMPTY.plus(5_000), TrophyHistogram.EMPTY));
    }

    @Test
    void 失敗したら待ってから同じクランを取り直す() throws IOException {
        found("#AAA");
        when(apiClient.getClanUncached("#AAA")).thenThrow(new ApiRateLimitException("429", null))
                .thenReturn(clan(member(5_000, "20270110T010000.000Z")));

        run(3);
        verify(apiClient, times(1)).getClanUncached("#AAA");
        clock.advance(Duration.ofMinutes(1));
        run(1);

        verify(apiClient, times(2)).getClanUncached("#AAA");
        verify(censusService).publish(any());
    }

    @Test
    void その日の分を数え終わっていれば次の日の時刻まで動かない() throws IOException {
        found("#AAA");
        when(censusService.latestDate()).thenReturn(Optional.of(TODAY));
        when(apiClient.getClanUncached("#AAA")).thenReturn(clan());

        run(2);
        clock.advance(Duration.ofHours(24).minusSeconds(1));
        run(2);
        verify(apiClient, never()).getClanUncached(anyString());
        clock.advance(Duration.ofSeconds(1));
        run(2);

        verify(apiClient).getClanUncached("#AAA");
    }

    @Test
    void 始める時刻の前に起動しても前の日の分が無ければ前の日の分として数える() throws IOException {
        found("#AAA");
        clock.advance(Duration.ofHours(-19));
        when(censusService.latestDate()).thenReturn(Optional.of(TODAY.minusDays(2)));
        when(apiClient.getClanUncached("#AAA")).thenReturn(clan());

        run(2);

        verify(censusService).publish(new ClanSample(TODAY.minusDays(1), 1, 1, 0, 0, 0,
                TrophyHistogram.EMPTY, TrophyHistogram.EMPTY));
    }

    @Test
    void まだクランを見つけていなければ何もしない() {
        run(3);

        verify(apiClient, never()).getClanUncached(anyString());
        verify(censusService, never()).publish(any());
    }

    private void run(int times) {
        for (int i = 0; i < times; i++) {
            sampler.sampleNext();
        }
    }

    private void found(String... tags) throws IOException {
        Files.write(clanQueueDir.resolve("discovered.txt"), List.of(tags));
    }

    private static ClanResponse clan(ClanResponse.Member... members) {
        return new ClanResponse("#AAA", "clan", null, 0, 0, members.length, List.of(members), null, 0, 0, null);
    }

    private static ClanResponse.Member member(int trophies, String lastSeen) {
        return new ClanResponse.Member("#P", "name", "member", trophies, 0, lastSeen, 1);
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
