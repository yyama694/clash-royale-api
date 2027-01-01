package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DeckWinRatesTest {

    private static final Instant COLLECTED_AT = Instant.parse("2026-12-31T06:50:00Z");
    private static final List<CardForm> FORMS = List.of(CardForm.EVOLUTION, CardForm.HERO, CardForm.NORMAL,
            CardForm.NORMAL, CardForm.NORMAL, CardForm.NORMAL, CardForm.NORMAL, CardForm.NORMAL);

    private static List<Integer> deck(int firstId) {
        return IntStream.range(firstId, firstId + 8).boxed().toList();
    }

    private static TopBattle.Side side(String tag, int crowns, List<Integer> deck) {
        return new TopBattle.Side(tag, deck, crowns, 2.0);
    }

    private static TopBattle battle(int hour, TopBattle.Side first, TopBattle.Side second) {
        return new TopBattle(Instant.parse("2026-12-30T00:00:00Z").plusSeconds(hour * 3600L), first, second);
    }

    /** 上位にいる人。今使っているデッキは、対戦のものとは別のデッキ。 */
    private static TopDecks.SampledDeck ranked(String tag, int rank) {
        return sampled(tag, rank, deck(9000 + 10 * rank));
    }

    private static TopDecks.SampledDeck sampled(String tag, int rank, List<Integer> deck) {
        return new TopDecks.SampledDeck(deck, 159000000,
                new TopDecks.Player(tag, "name of " + tag, rank, 2500, List.of(), 16, FORMS));
    }

    private static Map<Set<Integer>, DeckWinRates.DeckRecord> count(List<TopDecks.SampledDeck> sampled,
            TopBattle... battles) {
        return DeckWinRates.of(new TopDecks(COLLECTED_AT, sampled), List.of(battles)).decks().stream()
                .collect(Collectors.toMap(deck -> Set.copyOf(deck.cardIds()), Function.identity()));
    }

    @Test
    void 両者の側から数え_引き分けは戦数だけに入れ_同じデッキどうしの対戦は数えない() {
        TopDecks topDecks = new TopDecks(COLLECTED_AT, List.of(ranked("#A", 1)), YearMonth.of(2026, 11));

        DeckWinRates result = DeckWinRates.of(topDecks, List.of(
                battle(1, side("#A", 3, deck(0)), side("#B", 1, deck(10))),
                battle(2, side("#A", 1, deck(0)), side("#B", 1, deck(10))),
                battle(3, side("#A", 1, deck(0)), side("#B", 0, deck(0).reversed()))));

        assertEquals(COLLECTED_AT, result.collectedAt());
        assertEquals(YearMonth.of(2026, 11), result.finishedSeason());
        assertEquals(2, result.battles());
        Map<Set<Integer>, DeckWinRates.DeckRecord> decks = result.decks().stream()
                .collect(Collectors.toMap(deck -> Set.copyOf(deck.cardIds()), Function.identity()));
        assertEquals(2, decks.size());
        assertEquals(2, decks.get(Set.copyOf(deck(0))).battles());
        assertEquals(1, decks.get(Set.copyOf(deck(0))).wins());
        assertEquals(2, decks.get(Set.copyOf(deck(10))).battles());
        assertEquals(0, decks.get(Set.copyOf(deck(10))).wins());
    }

    @Test
    void 使った人数と_1人で最も多く使った人の対戦数を数える() {
        DeckWinRates.DeckRecord deck = count(List.of(),
                battle(1, side("#A", 1, deck(0)), side("#B", 0, deck(10))),
                battle(2, side("#A", 1, deck(0)), side("#C", 0, deck(20))),
                battle(3, side("#D", 0, deck(30)), side("#E", 1, deck(0).reversed()))).get(Set.copyOf(deck(0)));

        assertEquals(3, deck.battles());
        assertEquals(2, deck.players());
        assertEquals(2, deck.maxPlayerBattles());
    }

    @Test
    void 画面に出すのは使った人のうち最上位の人の最も新しい対戦の並び順と形とタワーユニット() {
        List<Integer> reordered = deck(0).reversed();
        DeckWinRates.DeckRecord deck = count(List.of(ranked("#A", 12), ranked("#B", 3), ranked("#C", 1)),
                battle(1, new TopBattle.Side("#B", deck(0), 1, 2.0, FORMS.reversed(), 159000001),
                        side("#C", 0, deck(10))),
                battle(2, new TopBattle.Side("#B", reordered, 1, 2.0, FORMS, 159000002), side("#C", 0, deck(10))),
                battle(3, new TopBattle.Side("#A", deck(0), 1, 2.0, FORMS, 159000003), side("#C", 0, deck(10))))
                .get(Set.copyOf(deck(0)));

        assertEquals(reordered, deck.cardIds());
        assertEquals(CardForm.EVOLUTION, deck.formAt(0));
        assertEquals(159000002, deck.towerTroopId());
        assertEquals(new DeckWinRates.TopPlayer("#B", "name of #B", 3), deck.top());
    }

    @Test
    void 形の分からない対戦は_順位が上の人のものでも_今使っている人のデッキより後にする() {
        List<Integer> current = deck(0).reversed();
        DeckWinRates.DeckRecord deck = count(List.of(ranked("#A", 1), sampled("#B", 50, current)),
                battle(1, side("#A", 1, deck(0)), side("#C", 0, deck(10)))).get(Set.copyOf(deck(0)));

        assertEquals(current, deck.cardIds());
        assertEquals(FORMS, deck.forms());
        assertEquals(159000000, deck.towerTroopId());
        assertEquals(50, deck.top().rank());
    }

    @Test
    void 使った人が今の上位に1人もいなければ最上位の人は無い() {
        DeckWinRates.DeckRecord deck = count(List.of(ranked("#Z", 1)),
                battle(1, side("#A", 1, deck(0)), side("#B", 0, deck(10)))).get(Set.copyOf(deck(0)));

        assertNull(deck.top());
        assertNull(deck.towerTroopId());
        assertEquals(CardForm.NORMAL, deck.formAt(0));
    }

    private static DeckWinRates.DeckRecord record(int firstId, int battles, int wins, int players,
            int maxPlayerBattles) {
        return new DeckWinRates.DeckRecord(deck(firstId), List.of(), null, null, battles, wins, players,
                maxPlayerBattles);
    }

    @Test
    void 対戦数と人数が足りて1人に偏っていないデッキだけを_100勝100敗を足した勝率の高い順に出す() {
        DeckWinRates.DeckRecord fewBattlesHighRate = record(0, 50, 34, 10, 15);
        DeckWinRates.DeckRecord manyBattles = record(10, 800, 460, 60, 40);
        DeckWinRates.DeckRecord sameEstimateFewer = record(20, 100, 50, 10, 30);
        DeckWinRates.DeckRecord sameEstimateMore = record(30, 300, 150, 30, 20);
        DeckWinRates.DeckRecord tooFewBattles = record(40, 49, 49, 10, 5);
        DeckWinRates.DeckRecord tooFewPlayers = record(50, 100, 80, 9, 20);
        DeckWinRates.DeckRecord onePlayer = record(60, 100, 80, 10, 31);
        DeckWinRates winRates = new DeckWinRates(COLLECTED_AT, null, 500, List.of(sameEstimateFewer,
                fewBattlesHighRate, manyBattles, sameEstimateMore, tooFewBattles, tooFewPlayers, onePlayer));

        assertEquals(List.of(manyBattles, fewBattlesHighRate, sameEstimateMore, sameEstimateFewer),
                winRates.ranked());
        // 実際の勝率は68%と57.5%。戦数の少ない方ほど50%に近づく。
        assertEquals(54, fewBattlesHighRate.estimatedWinRatePercent());
        assertEquals(56, manyBattles.estimatedWinRatePercent());
    }
}
