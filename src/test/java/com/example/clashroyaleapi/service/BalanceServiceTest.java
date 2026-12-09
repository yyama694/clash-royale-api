package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.BalanceUsage;
import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.CardUsage;
import com.example.clashroyaleapi.domain.TopDecks;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BalanceServiceTest {

    private static CardUsage usage(String time, List<Integer> deck) {
        return CardUsage.of(new TopDecks(Instant.parse(time), List.of(
                new TopDecks.SampledDeck(deck, null), new TopDecks.SampledDeck(List.of(9), null))));
    }

    @Test
    void 後の調整で同じカードの別の形が変わっても次の調整の前の集計で止める() {
        List<BalanceUpdate> updates = BalanceUpdate.parse(List.of(
                "update\t2026-10-06\thttps://example.com/1",
                "change\tSkeleton Barrel\tnormal\tnerf\tdamage\t1\t2\t3",
                "change\tKnight\tnormal\tbuff\tdamage\t1\t2\t3",
                "update\t2026-10-19\thttps://example.com/2",
                "change\tSkeleton Barrel\tevolution\trework\tdeathDamage\t192\t163\t-15"));
        CardUsageService cardUsageService = mock(CardUsageService.class);
        CardService cardService = mock(CardService.class);
        when(cardService.cardsByName()).thenReturn(Map.of(
                "Skeleton Barrel", new CardsResponse.Card(1, "Skeleton Barrel", 14, null, 3, "common", null),
                "Knight", new CardsResponse.Card(2, "Knight", 14, null, 3, "common", null)));
        when(cardUsageService.firstOn(any())).thenReturn(Optional.empty());
        when(cardUsageService.lastBefore(Instant.parse("2026-10-06T00:00:00Z")))
                .thenReturn(Optional.of(usage("2026-10-05T07:00:00Z", List.of(1, 2))));
        when(cardUsageService.lastBefore(Instant.parse("2026-10-19T00:00:00Z")))
                .thenReturn(Optional.of(usage("2026-10-18T07:00:00Z", List.of(2))));
        when(cardUsageService.current()).thenReturn(Optional.of(usage("2026-10-20T07:00:00Z", List.of(1))));
        BalanceService service = new BalanceService(updates, Map.of(), cardUsageService, cardService);

        BalanceUsage october6 = service.usage(service.update(LocalDate.of(2026, 10, 6)).orElseThrow());

        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.BEFORE_NEXT, 0, 0.0)),
                october6.of("Skeleton Barrel", CardForm.NORMAL).after());
        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.NOW, 0, 0.0)),
                october6.of("Knight", CardForm.NORMAL).after());
        assertEquals(50.0, october6.of("Knight", CardForm.NORMAL).before());
    }

    @Test
    void 暫定版は今の使用率だけで_前の調整の推移を止めず_カード詳細画面にも出さない() {
        List<BalanceUpdate> updates = BalanceUpdate.parse(List.of(
                "update\t2026-10-06\thttps://example.com/1",
                "change\tKnight\tnormal\tbuff\tdamage\t1\t2\t3",
                "tentative\t2026-12-07\thttps://example.com/wip",
                "change\tKnight\tnormal\tnerf\tdamage\t2\t1\t-50",
                "change\tRoyal Chef\tnormal\tnerf\tcookingTimeAtBattleStart\t7s\t15s\t114"));
        CardUsageService cardUsageService = mock(CardUsageService.class);
        CardService cardService = mock(CardService.class);
        when(cardService.cardsByName()).thenReturn(Map.of(
                "Knight", new CardsResponse.Card(2, "Knight", 14, null, 3, "common", null),
                "Royal Chef", new CardsResponse.Card(159000004, "Royal Chef", 14, null, 0, "legendary", null)));
        when(cardUsageService.firstOn(any())).thenReturn(Optional.empty());
        when(cardUsageService.lastBefore(any()))
                .thenReturn(Optional.of(usage("2026-10-05T07:00:00Z", List.of(9))));
        when(cardUsageService.current()).thenReturn(Optional.of(CardUsage.of(new TopDecks(
                Instant.parse("2026-12-03T07:00:00Z"), List.of(
                        new TopDecks.SampledDeck(List.of(2), 159000004), new TopDecks.SampledDeck(List.of(9), null))))));
        BalanceService service = new BalanceService(updates, Map.of(), cardUsageService, cardService);

        BalanceUsage december = service.usage(service.update(LocalDate.of(2026, 12, 7)).orElseThrow());
        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.NOW, 0, 50.0)),
                december.of("Knight", CardForm.NORMAL).after());
        assertEquals(List.of(new BalanceUsage.Point(BalanceUsage.PointKind.NOW, 0, 50.0)),
                december.of("Royal Chef", CardForm.NORMAL).after());

        BalanceUsage october6 = service.usage(service.update(LocalDate.of(2026, 10, 6)).orElseThrow());
        assertEquals(BalanceUsage.PointKind.NOW, october6.of("Knight", CardForm.NORMAL).after().getLast().kind());

        assertEquals(List.of(LocalDate.of(2026, 10, 6)),
                service.updatesOf("Knight").stream().map(BalanceUpdate::date).toList());
    }

    @Test
    void 実施日が予定の日からずれた調整は予定の日から引ける() {
        List<BalanceUpdate> updates = BalanceUpdate.parse(List.of(
                "update\t2026-10-06\thttps://example.com/1",
                "update\t2026-12-08\thttps://example.com/2\tplanned=2026-12-07"));
        BalanceService service = new BalanceService(updates, Map.of(), mock(CardUsageService.class),
                mock(CardService.class));

        assertTrue(service.update(LocalDate.of(2026, 12, 7)).isEmpty());
        assertEquals(LocalDate.of(2026, 12, 8), service.movedFrom(LocalDate.of(2026, 12, 7)).orElseThrow().date());
        assertTrue(service.movedFrom(LocalDate.of(2026, 12, 8)).isEmpty());
        assertTrue(service.movedFrom(LocalDate.of(2026, 10, 6)).isEmpty());
    }
}
