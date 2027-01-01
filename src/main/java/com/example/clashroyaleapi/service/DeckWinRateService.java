package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.domain.DeckWinRates;
import com.example.clashroyaleapi.domain.TopBattle;
import com.example.clashroyaleapi.domain.TopDecks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * デッキの勝率画面。上位どうしの直近の対戦({@link TopBattleService})と、最新のデッキ集計({@link CardUsageService})から数える。
 */
@Service
public class DeckWinRateService {

    private static final Logger log = LoggerFactory.getLogger(DeckWinRateService.class);

    private final CardUsageService cardUsageService;
    private final TopBattleService topBattleService;
    private volatile Counted counted;

    public DeckWinRateService(CardUsageService cardUsageService, TopBattleService topBattleService) {
        this.cardUsageService = cardUsageService;
        this.topBattleService = topBattleService;
    }

    private record Counted(TopDecks topDecks, List<TopBattle> topBattles, Page page) {
    }

    /**
     * @param battles 数えた対戦の数
     * @param decks   画面に出す条件を満たすデッキ(勝率の目安の高い順)
     */
    public record Page(Instant collectedAt, YearMonth finishedSeason, int battles, List<DeckWinRates.DeckRecord> decks) {
    }

    /** デッキか対戦をまだ集めていなければ空。元になる集計は1日1回しか変わらないので、変わるまで数えた結果を使い回す。 */
    public Optional<Page> page() {
        TopDecks topDecks = cardUsageService.topDecks().orElse(null);
        List<TopBattle> topBattles = topBattleService.battles();
        if (topDecks == null || topBattles.isEmpty()) {
            return Optional.empty();
        }
        Counted current = counted;
        if (current == null || current.topDecks() != topDecks || current.topBattles() != topBattles) {
            current = new Counted(topDecks, topBattles, count(topDecks, topBattles));
            counted = current;
        }
        return Optional.of(current.page());
    }

    private static Page count(TopDecks topDecks, List<TopBattle> topBattles) {
        DeckWinRates winRates = DeckWinRates.of(topDecks, topBattles);
        List<DeckWinRates.DeckRecord> decks = winRates.ranked();
        log.info("deck win rates: counted {} battles ({} decks listed)", winRates.battles(), decks.size());
        return new Page(winRates.collectedAt(), winRates.finishedSeason(), winRates.battles(), decks);
    }
}
