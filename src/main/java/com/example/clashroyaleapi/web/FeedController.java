package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.SeasonCalendar;
import com.example.clashroyaleapi.service.BalanceService;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.service.RankingService;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * バランス調整・日ごとのランキングの動き・シーズンの最終順位の更新を知らせるAtomフィード(2026-12-18)。
 * クランのDiscordなどに置かれたRSSのボットが読み、更新のたびにリンクを流す。項目のリンクには ?from=rss を付けて、
 * ここから来た人を数える。言語は画面と同じ決め方(?lang= > Cookie > Accept-Language > 英語)で、ボットは
 * CookieもAccept-Languageも送らないことが多いので、案内するURLには ?lang= を付ける。
 */
@RestController
public class FeedController {

    static final String PATH = "/feed.xml";
    static final String CONTENT_TYPE = "application/atom+xml;charset=UTF-8";

    /** 日ごとのランキングの動きを載せる日数。1日1件なので、これより古い日はボットがもう読んでいる。 */
    static final int MOVEMENT_DAYS = 7;

    /** シーズンの最終順位を載せる数。1件ごとに公式APIを呼ぶので絞る。 */
    static final int SEASONS = 2;

    private final BalanceService balanceService;
    private final RankingHistoryService rankingHistoryService;
    private final RankingService rankingService;
    private final PageSummaries pageSummaries;
    private final LabelResolver labels;
    private final GlobalModelAttributes modelAttributes;

    // ボットは数分おきに読みに来る。日ごとの動きは記録のファイルを読むので、言語ごとに作った文書を使い回す。
    private final Cache<String, String> documents = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(15))
            .maximumSize(50)
            .build();

    public FeedController(BalanceService balanceService, RankingHistoryService rankingHistoryService,
            RankingService rankingService, PageSummaries pageSummaries, LabelResolver labels,
            GlobalModelAttributes modelAttributes) {
        this.balanceService = balanceService;
        this.rankingHistoryService = rankingHistoryService;
        this.rankingService = rankingService;
        this.pageSummaries = pageSummaries;
        this.labels = labels;
        this.modelAttributes = modelAttributes;
    }

    @GetMapping(value = PATH, produces = CONTENT_TYPE)
    public String feed(HttpServletRequest request, Locale locale) {
        String base = modelAttributes.siteBaseUrl(request);
        String language = locale.getLanguage();
        return documents.get(base + "|" + language, key -> render(base, locale));
    }

    private String render(String base, Locale locale) {
        String language = locale.getLanguage();
        String title = labels.message("app.name", locale) + ": " + labels.message("nav.balance", locale) + " / "
                + labels.message("nav.movements", locale);
        List<AtomFeed.Entry> entries = new ArrayList<>();
        Stream.of(balanceEntries(base, locale), movementEntries(base, locale), seasonEntries(base, locale))
                .flatMap(stream -> stream)
                .forEach(entries::add);
        return AtomFeed.render(title, Urls.withParam(base + PATH, WebConstants.LANGUAGE_PARAM, language),
                Urls.withParam(base + "/", WebConstants.LANGUAGE_PARAM, language), language, entries);
    }

    private Stream<AtomFeed.Entry> balanceEntries(String base, Locale locale) {
        return balanceService.updates().stream().map(update -> {
            String path = "/balance/" + update.date();
            // 暫定版を最終版に差し替えたら、別の項目としてもう一度知らせる。
            String id = base + path + (update.tentative() ? "#tentative" : "");
            return new AtomFeed.Entry(id, pageSummaries.balanceUpdateTitle(update, locale), link(base, path, locale),
                    pageSummaries.balanceSummary(List.of(update), locale), startOf(update));
        });
    }

    private static Instant startOf(BalanceUpdate update) {
        return update.date().atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private Stream<AtomFeed.Entry> movementEntries(String base, Locale locale) {
        return rankingHistoryService.archiveDays().stream()
                .limit(MOVEMENT_DAYS)
                .flatMap(day -> rankingHistoryService.day(day).stream().map(report -> {
                    String path = "/ranking/players/movements/" + day;
                    return new AtomFeed.Entry(base + path, pageSummaries.movementsTitle(report, day, locale),
                            link(base, path, locale), pageSummaries.movementsSummary(report, locale), endOf(day));
                }));
    }

    private static Instant endOf(LocalDate day) {
        return day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    /** 公式APIが失敗したら、そのときはシーズンの項目を載せない(フィード全体は返す)。 */
    private Stream<AtomFeed.Entry> seasonEntries(String base, Locale locale) {
        try {
            List<AtomFeed.Entry> entries = new ArrayList<>();
            rankingService.finishedSeasons().stream().limit(SEASONS).forEach(season ->
                    rankingService.finalStandings(season).ifPresent(players -> {
                        String path = "/ranking/players/seasons/" + season;
                        entries.add(new AtomFeed.Entry(base + path,
                                pageSummaries.seasonTitle(season, players, locale), link(base, path, locale),
                                pageSummaries.seasonSummary(season, players, locale),
                                SeasonCalendar.seasonEnd(season)));
                    }));
            return entries.stream();
        } catch (ClashRoyaleApiException e) {
            return Stream.empty();
        }
    }

    private static String link(String base, String path, Locale locale) {
        return Urls.withParam(Urls.withParam(base + path, WebConstants.LANGUAGE_PARAM, locale.getLanguage()),
                WebConstants.SOURCE_PARAM, "rss");
    }
}
