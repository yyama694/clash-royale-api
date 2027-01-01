package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.BalanceSnapshot;
import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.BalanceUsage;
import com.example.clashroyaleapi.domain.BalanceWinRates;
import com.example.clashroyaleapi.domain.CardUsage;
import com.example.clashroyaleapi.store.ClasspathFiles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * バランス調整の内容(公式のリリースノートを {@code balance/changes.tsv} に写したもの)と、調整の前後の使用率・勝率。
 */
@Service
public class BalanceService {

    private static final Logger log = LoggerFactory.getLogger(BalanceService.class);

    // 久しぶりにランキングに入った人の対戦履歴から、古い日の対戦が後から少しずつ増える。1週間たてば、ほとんど増えない。
    private static final int SETTLED_AFTER_DAYS = BalanceWinRates.DAYS + 7;

    private final List<BalanceUpdate> updates;
    private final Map<LocalDate, BalanceSnapshot> recordedBaselines;
    private final CardUsageService cardUsageService;
    private final CardService cardService;
    private final TopBattleService topBattleService;
    private final Map<LocalDate, CountedWinRates> winRates = new ConcurrentHashMap<>();

    /** @param topBattlesAt 数えたときの {@link TopBattleService#updatedAt()} */
    private record CountedWinRates(Instant topBattlesAt, BalanceWinRates rates) {
    }

    @Autowired
    public BalanceService(CardUsageService cardUsageService, CardService cardService,
            TopBattleService topBattleService) {
        this(BalanceUpdate.parse(ClasspathFiles.lines("balance/changes.tsv")),
                BalanceSnapshot.parse(ClasspathFiles.lines("balance/usage-before.tsv")), cardUsageService, cardService,
                topBattleService);
    }

    BalanceService(List<BalanceUpdate> updates, Map<LocalDate, BalanceSnapshot> recordedBaselines,
            CardUsageService cardUsageService, CardService cardService, TopBattleService topBattleService) {
        this.updates = updates;
        this.recordedBaselines = recordedBaselines;
        this.cardUsageService = cardUsageService;
        this.cardService = cardService;
        this.topBattleService = topBattleService;
    }

    /** 1回分で約2週間の対戦のファイルを読むので、最初に画面を開いた人を待たせないよう、起動の後に数えておく。 */
    @EventListener(ApplicationReadyEvent.class)
    void countWinRatesInBackground() {
        Thread.ofPlatform().daemon().name("balance-win-rates").start(() -> {
            long startedAt = System.nanoTime();
            try {
                updates.forEach(this::winRates);
            } catch (ClashRoyaleApiException e) {
                log.warn("could not count the win rates of the balance changes yet: {}", e.toString());
                return;
            }
            log.info("counted the win rates of {} balance changes in {} ms", updates.size(),
                    Duration.ofNanos(System.nanoTime() - startedAt).toMillis());
        });
    }

    /** 新しい調整から順に。 */
    public List<BalanceUpdate> updates() {
        return updates;
    }

    /** その日に実施した調整。 */
    public Optional<BalanceUpdate> update(LocalDate date) {
        return updates.stream().filter(update -> update.date().equals(date)).findFirst();
    }

    /** 暫定版をその日の予定で載せていて、実施日がずれた調整。 */
    public Optional<BalanceUpdate> movedFrom(LocalDate plannedDate) {
        return updates.stream().filter(update -> plannedDate.equals(update.plannedDate())).findFirst();
    }

    /** そのカードに触れた調整(新しい順)。カード詳細画面には確定したものだけを出すので、暫定版は除く(2026-12-03にユーザーが決定)。 */
    public List<BalanceUpdate> updatesOf(String card) {
        return updates.stream().filter(update -> !update.tentative() && update.touches(card)).toList();
    }

    /**
     * 調整の対象カードの使用率の推移(調整前・1日後・3日後・7日後・今)。そのカードが後の調整でまた変わっていれば、
     * 「今」の代わりに次の調整の前の最後の集計で止める。暫定版は今の使用率だけ。
     */
    public BalanceUsage usage(BalanceUpdate update) {
        Map<String, Integer> ids = cardService.cardsByName().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().id()));
        if (update.tentative()) {
            return BalanceUsage.current(update,
                    cardUsageService.current().map(usage -> BalanceSnapshot.of(usage, ids)).orElse(null));
        }
        Map<Integer, BalanceSnapshot> daysAfter = new HashMap<>();
        for (int days : BalanceUsage.DAYS_AFTER) {
            cardUsageService.firstOn(update.date().plusDays(days))
                    .ifPresent(usage -> daysAfter.put(days, BalanceSnapshot.of(usage, ids)));
        }
        Map<String, BalanceUsage.Next> nexts = new HashMap<>();
        for (BalanceUpdate.CardChanges changes : update.byCard()) {
            nextChange(changes.card(), update.date()).ifPresent(next -> {
                Instant start = startOf(next);
                nexts.put(changes.card(), new BalanceUsage.Next(start,
                        cardUsageService.lastBefore(start).map(usage -> BalanceSnapshot.of(usage, ids))
                                .orElse(null)));
            });
        }
        return BalanceUsage.of(update, baseline(update, ids).orElse(null), daysAfter,
                cardUsageService.current().map(usage -> BalanceSnapshot.of(usage, ids)).orElse(null), nexts);
    }

    /** そのカードの次の調整の日。暫定版はまだ実施していないので、前の調整の推移をそこで止めないよう数えない。 */
    private Optional<LocalDate> nextChange(String card, LocalDate date) {
        return updatesOf(card).stream().map(BalanceUpdate::date).filter(other -> other.isAfter(date))
                .min(Comparator.naturalOrder());
    }

    private Optional<LocalDate> previousChange(String card, LocalDate date) {
        return updatesOf(card).stream().map(BalanceUpdate::date).filter(other -> other.isBefore(date))
                .max(Comparator.naturalOrder());
    }

    /**
     * 調整の前後の、対象カードの勝率。暫定版は空。
     * 数えた結果は、対戦が増えるまで使い回す。期間が終わって1週間たってから数えたものは、その後も数え直さない。
     */
    public BalanceWinRates winRates(BalanceUpdate update) {
        if (update.tentative()) {
            return BalanceWinRates.NONE;
        }
        Instant topBattlesAt = topBattleService.updatedAt();
        Instant settledAt = startOf(update.date().plusDays(SETTLED_AFTER_DAYS + 1));
        return winRates.compute(update.date(), (date, counted) -> counted != null
                && (counted.topBattlesAt().equals(topBattlesAt) || !counted.topBattlesAt().isBefore(settledAt))
                        ? counted : new CountedWinRates(topBattlesAt, countWinRates(update))).rates();
    }

    private BalanceWinRates countWinRates(BalanceUpdate update) {
        Map<String, CardsResponse.Card> cardsByName = cardService.cardsByName();
        Map<Integer, BalanceWinRates.Periods> periods = new HashMap<>();
        for (BalanceUpdate.CardChanges changes : update.byCard()) {
            CardsResponse.Card card = cardsByName.get(changes.card());
            if (card != null) {
                periods.put(card.id(), BalanceWinRates.Periods.of(update.date(),
                        previousChange(changes.card(), update.date()).orElse(null),
                        nextChange(changes.card(), update.date()).orElse(null)));
            }
        }
        BalanceWinRates.Tally tally = new BalanceWinRates.Tally(periods);
        update.date().minusDays(BalanceWinRates.DAYS).datesUntil(update.date().plusDays(BalanceWinRates.DAYS + 1))
                .forEach(day -> tally.add(day, topBattleService.battlesOn(day)));
        return tally.result();
    }

    /**
     * 調整の前の使用率。実施日(UTC)より前の最後の集計を使う。集計の履歴より前の調整は、手で残した数字があればそれを使う。
     * 実施の時刻は公式の記事に無いので、実施日の0時(UTC)で区切る。
     */
    private Optional<BalanceSnapshot> baseline(BalanceUpdate update, Map<String, Integer> ids) {
        Optional<CardUsage> history = cardUsageService.lastBefore(startOf(update.date()));
        if (history.isPresent()) {
            return Optional.of(BalanceSnapshot.of(history.get(), ids));
        }
        return Optional.ofNullable(recordedBaselines.get(update.date()));
    }

    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
