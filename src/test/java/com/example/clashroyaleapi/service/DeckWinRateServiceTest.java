package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.domain.TopBattle;
import com.example.clashroyaleapi.domain.TopDecks;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeckWinRateServiceTest {

    private final CardUsageService cardUsageService = mock(CardUsageService.class);
    private final TopBattleService topBattleService = mock(TopBattleService.class);
    private final DeckWinRateService service = new DeckWinRateService(cardUsageService, topBattleService);

    private static List<TopBattle> battles() {
        return List.of(new TopBattle(Instant.parse("2026-12-30T00:00:00Z"),
                new TopBattle.Side("#A", List.of(1), 1, 2.0), new TopBattle.Side("#B", List.of(2), 0, 2.0)));
    }

    private static Optional<TopDecks> topDecks(String collectedAt) {
        return Optional.of(new TopDecks(Instant.parse(collectedAt), List.of()));
    }

    @Test
    void デッキか対戦をまだ集めていなければ空() {
        when(cardUsageService.topDecks()).thenReturn(Optional.empty());
        when(topBattleService.battles()).thenReturn(battles());
        assertEquals(Optional.empty(), service.page());

        when(cardUsageService.topDecks()).thenReturn(topDecks("2026-12-30T06:50:00Z"));
        when(topBattleService.battles()).thenReturn(List.of());
        assertEquals(Optional.empty(), service.page());
    }

    @Test
    void 集計が変わるまでは数えた結果を使い回し_変わったら次のrefreshで数え直す() {
        Optional<TopDecks> topDecks = topDecks("2026-12-30T06:50:00Z");
        List<TopBattle> battles = battles();
        when(cardUsageService.topDecks()).thenReturn(topDecks);
        when(topBattleService.battles()).thenReturn(battles);

        DeckWinRateService.Page first = service.page().orElseThrow();
        assertEquals(1, first.battles());
        assertEquals(Instant.parse("2026-12-30T06:50:00Z"), first.collectedAt());
        service.refresh();
        assertSame(first, service.page().orElseThrow());

        when(topBattleService.battles()).thenReturn(battles());
        assertSame(first, service.page().orElseThrow());
        service.refresh();
        assertNotSame(first, service.page().orElseThrow());

        when(cardUsageService.topDecks()).thenReturn(topDecks("2026-12-31T06:50:00Z"));
        service.refresh();
        assertEquals(Instant.parse("2026-12-31T06:50:00Z"), service.page().orElseThrow().collectedAt());
    }
}
