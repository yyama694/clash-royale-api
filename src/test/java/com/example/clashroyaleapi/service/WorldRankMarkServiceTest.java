package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.PlayerRankingResponse;
import com.example.clashroyaleapi.client.exception.ApiUnavailableException;
import com.example.clashroyaleapi.domain.WorldRankMark;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorldRankMarkServiceTest {

    private RankingService rankingService;
    private RankingHistoryService historyService;
    private ClashRoyaleApiClient apiClient;
    private WorldRankMarkService service;

    @BeforeEach
    void setUp() {
        rankingService = mock(RankingService.class);
        historyService = mock(RankingHistoryService.class);
        apiClient = mock(ClashRoyaleApiClient.class);
        when(historyService.seasonBestRanks()).thenReturn(Map.of());
        service = new WorldRankMarkService(rankingService, historyService, apiClient, Duration.ZERO);
    }

    private static PlayerRankingResponse.RankedPlayer ranked(String tag, int rank) {
        return new PlayerRankingResponse.RankedPlayer(tag, tag, 3000 - rank, rank, null);
    }

    private void standings(String season, PlayerRankingResponse.RankedPlayer... players) {
        when(apiClient.getFinishedSeasonPathOfLegendRankingsUncached(eq(season), anyInt())).thenReturn(List.of(players));
    }

    // 本物のタグに「O」は無い(Tags.normalize が 0 に直す)ので、テストのタグにも使わない。
    @Test
    void 今シーズンの最高順位があればそれを出し_無ければ過去の最終順位の最高を出す() {
        when(historyService.seasonBestRanks()).thenReturn(Map.of("#CUR", 50));
        when(rankingService.finishedSeasons()).thenReturn(List.of(YearMonth.of(2024, 4), YearMonth.of(2024, 3)));
        standings("2024-04", ranked("#CUR", 3), ranked("#PAST", 7));
        standings("2024-03", ranked("#PAST", 2));

        service.refreshPastSeasons();

        assertEquals(Map.of(
                        "#CUR", new WorldRankMark(50, null),
                        "#PAST", new WorldRankMark(2, YearMonth.of(2024, 3))),
                service.marksOf(List.of("#cur", "past", "#NIL")));
    }

    @Test
    void 一人の印はタグの書き方が違っても引け_世界の上位に入ったと分からなければ空() {
        when(historyService.seasonBestRanks()).thenReturn(Map.of("#CUR", 50));

        assertEquals(Optional.of(new WorldRankMark(50, null)), service.markOf("cur"));
        assertEquals(Optional.empty(), service.markOf("#NIL"));
    }

    @Test
    void 読み込んだシーズンは読み直さず_空や失敗だったシーズンは次の回に読み直す() {
        when(rankingService.finishedSeasons()).thenReturn(
                List.of(YearMonth.of(2024, 6), YearMonth.of(2024, 5), YearMonth.of(2024, 4)));
        standings("2024-04", ranked("#A", 1));
        when(apiClient.getFinishedSeasonPathOfLegendRankingsUncached(eq("2024-05"), anyInt()))
                .thenReturn(List.of(), List.of(ranked("#B", 2)));
        when(apiClient.getFinishedSeasonPathOfLegendRankingsUncached(eq("2024-06"), anyInt()))
                .thenThrow(new ApiUnavailableException("boom", null))
                .thenReturn(List.of(ranked("#C", 3)));

        service.refreshPastSeasons();
        assertEquals(Map.of("#A", new WorldRankMark(1, YearMonth.of(2024, 4))),
                service.marksOf(List.of("#A", "#B", "#C")));

        service.refreshPastSeasons();
        service.refreshPastSeasons();
        assertEquals(3, service.marksOf(List.of("#A", "#B", "#C")).size());
        verify(apiClient, times(1)).getFinishedSeasonPathOfLegendRankingsUncached(eq("2024-04"), anyInt());
        verify(apiClient, times(2)).getFinishedSeasonPathOfLegendRankingsUncached(eq("2024-05"), anyInt());
        verify(apiClient, times(2)).getFinishedSeasonPathOfLegendRankingsUncached(eq("2024-06"), anyInt());
    }

    @Test
    void 対戦履歴では対戦相手だけ_対戦詳細では両側の印を引く() {
        when(historyService.seasonBestRanks()).thenReturn(Map.of("#ME", 10, "#RIV", 20));
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z", new BattleLogEntry.GameMode("Ladder"),
                List.of(new BattleLogEntry.Participant("#ME", "Me", 1, List.of(), List.of(), null)),
                List.of(new BattleLogEntry.Participant("#RIV", "Riv", 1, List.of(), List.of(), null)), null);

        assertEquals(Map.of("#RIV", new WorldRankMark(20, null)), service.marksOfOpponents(List.of(battle)));
        assertEquals(2, service.marksOf(battle).size());
    }
}
