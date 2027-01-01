package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.dto.ClanRankingResponse;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.ClanSearchResponse;
import com.example.clashroyaleapi.client.dto.PlayerRankingResponse;
import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.domain.BalanceSnapshot;
import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.BalanceUsage;
import com.example.clashroyaleapi.domain.BalanceWinRates;
import com.example.clashroyaleapi.domain.BattleExclusion;
import com.example.clashroyaleapi.domain.BattleResult;
import com.example.clashroyaleapi.domain.CardAbility;
import com.example.clashroyaleapi.domain.CardCollection;
import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.CardGuide;
import com.example.clashroyaleapi.domain.CardLevel;
import com.example.clashroyaleapi.domain.CardMatchups;
import com.example.clashroyaleapi.domain.CardStats;
import com.example.clashroyaleapi.domain.CardUsage;
import com.example.clashroyaleapi.domain.ClanMates;
import com.example.clashroyaleapi.domain.ClanType;
import com.example.clashroyaleapi.domain.ClanWarHistory;
import com.example.clashroyaleapi.domain.ClanWarParticipation;
import com.example.clashroyaleapi.domain.Country;
import com.example.clashroyaleapi.domain.CurrentDeck;
import com.example.clashroyaleapi.domain.DailyBattles;
import com.example.clashroyaleapi.domain.DailyQuiz;
import com.example.clashroyaleapi.domain.Deck;
import com.example.clashroyaleapi.domain.DeckWinRates;
import com.example.clashroyaleapi.domain.ElixirLeak;
import com.example.clashroyaleapi.domain.FavoriteFetch;
import com.example.clashroyaleapi.domain.GameText;
import com.example.clashroyaleapi.domain.LastWarParticipation;
import com.example.clashroyaleapi.domain.MemberActivity;
import com.example.clashroyaleapi.domain.PlayerBattleStats;
import com.example.clashroyaleapi.domain.PlayerCensus;
import com.example.clashroyaleapi.domain.PlayerComparison;
import com.example.clashroyaleapi.domain.PlayerNameMatch;
import com.example.clashroyaleapi.domain.PopularDeck;
import com.example.clashroyaleapi.domain.ProPlayer;
import com.example.clashroyaleapi.domain.QuizQuestion;
import com.example.clashroyaleapi.domain.RankChange;
import com.example.clashroyaleapi.domain.RankedLeague;
import com.example.clashroyaleapi.domain.RankedStanding;
import com.example.clashroyaleapi.domain.RankingMovements;
import com.example.clashroyaleapi.domain.RankingSnapshot;
import com.example.clashroyaleapi.domain.SeasonCalendar;
import com.example.clashroyaleapi.domain.SeasonRankLog;
import com.example.clashroyaleapi.domain.SimilarDecks;
import com.example.clashroyaleapi.domain.TopDecks;
import com.example.clashroyaleapi.domain.TrophyChange;
import com.example.clashroyaleapi.domain.TrophyHistogram;
import com.example.clashroyaleapi.domain.WinLoseStreak;
import com.example.clashroyaleapi.domain.WorldRankMark;
import com.example.clashroyaleapi.service.CardIcon;
import com.example.clashroyaleapi.service.CardImageService;
import com.example.clashroyaleapi.service.CardService;
import com.example.clashroyaleapi.service.PlayerRanking;
import com.example.clashroyaleapi.service.ProPlayerService;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.service.RankingService;
import com.example.clashroyaleapi.web.view.BalanceUpdateView;
import com.example.clashroyaleapi.web.view.BattleDetailView;
import com.example.clashroyaleapi.web.view.BattleStatsView;
import com.example.clashroyaleapi.web.view.BattleSummaryView;
import com.example.clashroyaleapi.web.view.CardCatalogGroupView;
import com.example.clashroyaleapi.web.view.CardCatalogItemView;
import com.example.clashroyaleapi.web.view.CardCollectionView;
import com.example.clashroyaleapi.web.view.CardDetailView;
import com.example.clashroyaleapi.web.view.CardMatchupsView;
import com.example.clashroyaleapi.web.view.CardOptionView;
import com.example.clashroyaleapi.web.view.CardPerformanceView;
import com.example.clashroyaleapi.web.view.CardStatsView;
import com.example.clashroyaleapi.web.view.CardUsageView;
import com.example.clashroyaleapi.web.view.CardView;
import com.example.clashroyaleapi.web.view.ClanJoinView;
import com.example.clashroyaleapi.web.view.ClanMatesView;
import com.example.clashroyaleapi.web.view.ClanMemberView;
import com.example.clashroyaleapi.web.view.ClanRankingRowView;
import com.example.clashroyaleapi.web.view.ClanSummaryView;
import com.example.clashroyaleapi.web.view.ClanWarHistoryView;
import com.example.clashroyaleapi.web.view.ClanWarView;
import com.example.clashroyaleapi.web.view.CountryOptionView;
import com.example.clashroyaleapi.web.view.CurrentDeckView;
import com.example.clashroyaleapi.web.view.DailyRecordView;
import com.example.clashroyaleapi.web.view.DayLinkView;
import com.example.clashroyaleapi.web.view.DeckFilterRowView;
import com.example.clashroyaleapi.web.view.DeckMetaView;
import com.example.clashroyaleapi.web.view.ElixirBadgeView;
import com.example.clashroyaleapi.web.view.ElixirLeakView;
import com.example.clashroyaleapi.web.view.FavoriteClanView;
import com.example.clashroyaleapi.web.view.FavoritePlayerView;
import com.example.clashroyaleapi.web.view.FavoriteRowStatus;
import com.example.clashroyaleapi.web.view.LastWarView;
import com.example.clashroyaleapi.web.view.OpponentView;
import com.example.clashroyaleapi.web.view.ParticipantView;
import com.example.clashroyaleapi.web.view.PlayerComparisonView;
import com.example.clashroyaleapi.web.view.PlayerCountView;
import com.example.clashroyaleapi.web.view.PlayerLinkView;
import com.example.clashroyaleapi.web.view.PlayerNameMatchView;
import com.example.clashroyaleapi.web.view.ProBadgeView;
import com.example.clashroyaleapi.web.view.ProPlayerView;
import com.example.clashroyaleapi.web.view.PlayerProfileView;
import com.example.clashroyaleapi.web.view.PlayerProgressView;
import com.example.clashroyaleapi.web.view.PlayerRankingRowView;
import com.example.clashroyaleapi.web.view.PlayerRankingView;
import com.example.clashroyaleapi.web.view.PopularDeckView;
import com.example.clashroyaleapi.web.view.QuizView;
import com.example.clashroyaleapi.web.view.RankChangeView;
import com.example.clashroyaleapi.web.view.RankedStandingView;
import com.example.clashroyaleapi.web.view.RoundView;
import com.example.clashroyaleapi.web.view.RankHistoryView;
import com.example.clashroyaleapi.web.view.RankingReportView;
import com.example.clashroyaleapi.web.view.SeasonLinkView;
import com.example.clashroyaleapi.web.view.SeasonScheduleView;
import com.example.clashroyaleapi.web.view.SimilarDecksView;
import com.example.clashroyaleapi.web.view.TopPlayerDeckView;
import com.example.clashroyaleapi.web.view.Trend;
import com.example.clashroyaleapi.web.view.TrophyChangeView;
import com.example.clashroyaleapi.web.view.TrophyDistributionView;
import com.example.clashroyaleapi.web.view.WinRateDeckView;
import com.example.clashroyaleapi.web.view.WorldRankMarkView;

import com.ibm.icu.text.Collator;
import com.ibm.icu.text.DateFormat;
import com.ibm.icu.text.ListFormatter;
import com.ibm.icu.text.MeasureFormat;
import com.ibm.icu.util.Measure;
import com.ibm.icu.util.MeasureUnit;
import com.ibm.icu.util.TimeZone;
import com.ibm.icu.util.ULocale;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * APIのDTOを、表示用に解決済みのViewModelへ変換する。
 * テンプレート側からロジック(勝敗判定・ラベル解決)を追い出すのが目的。
 */
@Component
public class ViewMapper {

    // 船のバトルは守備側を本人が操作せず、消費漏れも7割が0だった(2026-10-18に279戦で確認)ので、消費漏れを出さない。
    private static final String BOAT_BATTLE_TYPE = "boatBattle";
    private static final String TILES = "tiles";
    /** トロフィーの分布の表の、1行ごとのトロフィーの差。 */
    private static final int TROPHY_ROW_STEP = 1_000;
    private static final Pattern TIMES = Pattern.compile("(.+)x(\\d+)");
    private static final Pattern MINUTES_SECONDS = Pattern.compile("(\\d+)m(\\d+(?:\\.\\d+)?)s");
    private static final Pattern GAME_TEXT_ID = Pattern.compile("TID_[A-Z0-9_]+");
    private static final Pattern STAT_TOKEN = Pattern.compile("\\{([st]):([^}]+)}");
    private static final Pattern DECIMAL = Pattern.compile("\\d+\\.\\d+");

    private final LabelResolver labels;
    private final CountryNames countryNames;
    private final TimeFormatter timeFormatter;
    private final CardImageService cardImages;

    public ViewMapper(LabelResolver labels, CountryNames countryNames, TimeFormatter timeFormatter,
            CardImageService cardImages) {
        this.labels = labels;
        this.countryNames = countryNames;
        this.timeFormatter = timeFormatter;
        this.cardImages = cardImages;
    }

    /**
     * viewerTag は対戦履歴を見ているプレイヤーのタグ。2v2で味方と区別するために使う。
     * worldRanks は対戦相手の世界順位の印(キーは正規化したタグ。WorldRankMarkService#marksOf)。
     */
    public List<BattleSummaryView> toBattleSummaries(List<BattleLogEntry> battleLog, String viewerTag,
            Map<String, WorldRankMark> worldRanks, Locale locale) {
        return battleLog.stream()
                .filter(BattleResult::hasBothSides)
                .map(battle -> toBattleSummary(battle, viewerTag, worldRanks, locale))
                .toList();
    }

    /**
     * battle は両側がそろったもの(PlayerService#findBattle が片側の欠けた対戦を返さない)。
     * worldRanks は両側の世界順位の印(キーは正規化したタグ)。
     */
    public BattleDetailView toBattleDetail(BattleLogEntry battle, String viewerTag,
            Map<String, WorldRankMark> worldRanks, Locale locale) {
        BattleResult teamResult = BattleResult.of(battle);
        BattleResult.Score score = BattleResult.scoreOf(battle);
        // デュエルは1対1なので、ラウンドの相手はそれぞれ反対側の1人。
        List<BattleLogEntry.Round> teamRounds = score.rounds() ? battle.team().get(0).rounds() : null;
        List<BattleLogEntry.Round> opponentRounds = score.rounds() ? battle.opponent().get(0).rounds() : null;
        return new BattleDetailView(
                battle.battleTime(),
                timeFormatter.apiTimestamp(battle.battleTime(), locale),
                gameModeOf(battle, locale),
                toParticipants(viewerFirst(battle.team(), viewerTag), teamResult, score.team(), score.rounds(),
                        opponentRounds, battle, viewerTag, worldRanks, locale),
                toParticipants(battle.opponent(), teamResult.opposite(), score.opponent(), score.rounds(),
                        teamRounds, battle, viewerTag, worldRanks, locale));
    }

    /** デッキが空(公式APIが返さなかった)の場合は、画面に案内文を出すため空を返す。 */
    public CurrentDeckView toCurrentDeck(CurrentDeck deck, Locale locale) {
        return new CurrentDeckView(
                toCards(deck.cards(), false, locale),
                toCards(deck.supportCards(), true, locale),
                toDeckMeta(deck.cards(), deck.supportCards()),
                deck.completedFromBattle());
    }

    /**
     * バランス調整1回分。カードの名前・画像はカード一覧から引き、一覧に無いカード(名前の変わったカードなど)は英語名のまま出す。
     *
     * @param usage    対象カードの使用率の推移
     * @param winRates 対象カードの勝率の前後
     */
    public BalanceUpdateView toBalanceUpdate(BalanceUpdate update, BalanceUsage usage, BalanceWinRates winRates,
            Map<String, CardsResponse.Card> cardsByName, Locale locale) {
        boolean tentative = update.tentative();
        Map<BalanceUpdate.Kind, List<BalanceUpdateView.CardChangeView>> byKind = new LinkedHashMap<>();
        for (BalanceUpdate.CardChanges changes : update.byCard()) {
            byKind.computeIfAbsent(changes.kind(), kind -> new ArrayList<>())
                    .add(toCardChange(changes, usage.of(changes.card(), changes.form()), winRates, tentative,
                            cardsByName, locale));
        }
        List<BalanceUpdateView.KindGroup> groups = byKind.entrySet().stream()
                .map(entry -> new BalanceUpdateView.KindGroup(entry.getKey().code(),
                        labels.message("balance.kind." + entry.getKey().code(), locale), List.copyOf(entry.getValue())))
                .toList();
        List<String> digests = byKind.keySet().stream()
                .flatMap(kind -> tentative
                        ? usage.mostUsed(update, kind).map(leader -> balanceLeader(kind, leader, locale)).stream()
                        : usage.digest(update, kind).map(digest -> balanceDigest(kind, digest, locale)).stream())
                .toList();
        List<BalanceUsage.Point> points = update.byCard().stream()
                .flatMap(changes -> usage.of(changes.card(), changes.form()).after().stream())
                .toList();
        BalanceSnapshot before = usage.before();
        Optional<String> localizedSource = update.localizedSourceUrl(locale);
        String sourceLabel = tentative
                ? (localizedSource.isPresent() ? "balance.sourceTentativeLocalized" : "balance.sourceTentative")
                : (localizedSource.isPresent() ? "balance.sourceLocalized" : "balance.source");
        return new BalanceUpdateView(update.date().toString(), tentative,
                labels.message(tentative ? "balance.update.headingTentative" : "balance.update.heading", locale,
                        IcuDates.day(update.date())),
                localizedSource.orElse(update.sourceUrl()),
                labels.message(sourceLabel, locale),
                groups, digests,
                before == null ? null : labels.message("balance.date", locale, IcuDates.day(before.collectedOn())),
                before == null ? null : before.sampleSize(),
                usage.latest() == null ? null : usage.latest().sampleSize(),
                points.stream().anyMatch(point -> point.kind() == BalanceUsage.PointKind.DAYS_AFTER),
                points.stream().anyMatch(point -> point.kind() == BalanceUsage.PointKind.BEFORE_NEXT),
                update.changes().stream().anyMatch(change -> change.form() != CardForm.NORMAL),
                !winRates.isEmpty());
    }

    private BalanceUpdateView.CardChangeView toCardChange(BalanceUpdate.CardChanges changes,
            BalanceUsage.Series series, BalanceWinRates winRates, boolean tentative,
            Map<String, CardsResponse.Card> cardsByName, Locale locale) {
        CardsResponse.Card card = cardsByName.get(changes.card());
        CardsResponse.Card.IconUrls icons = card == null ? null : card.iconUrls();
        String iconUrl = icons == null ? null
                : url(iconFor(card.name(), changes.form(), icons.medium(), icons.evolutionMedium(),
                        icons.heroMedium()), CardIcon::thumb);
        return new BalanceUpdateView.CardChangeView(card == null ? 0 : card.id(),
                labels.cardName(changes.card(), locale), iconUrl, formLabel(changes.form(), locale),
                changes.kind().code(), labels.message("balance.kind." + changes.kind().code(), locale),
                changes.changes().stream().map(change -> balanceLine(change, locale)).toList(),
                tentative ? currentUsage(series, locale) : balanceUsage(series, locale),
                card == null ? null : winRates.of(card.id()).map(change -> balanceWinRate(change, locale)).orElse(null));
    }

    /** 「世界トップ層での勝率: 調整前7日間 47.4% → 調整後7日間 50.3%(+2.9ポイント)」。はっきりしない差は「差は誤差の範囲」。 */
    private String balanceWinRate(BalanceWinRates.Change change, Locale locale) {
        return labels.message("balance.winRate.series", locale,
                change.before().days(), oneDecimal(change.before().percent()),
                change.after().days(), oneDecimal(change.after().percent()),
                change.clear() ? labels.message("balance.winRate.delta", locale, change.delta())
                        : labels.message("balance.winRate.unclear", locale));
    }

    /** 暫定版の「世界トップ層の今の使用率: 38.9%」。集計が無ければ null。 */
    private String currentUsage(BalanceUsage.Series series, Locale locale) {
        return series.last()
                .map(point -> labels.message("balance.usage.current", locale, oneDecimal(point.percent())))
                .orElse(null);
    }

    /** 「世界トップ層の使用率: 調整前 38.9% → 1日後 36.0% → 今 34.3%(-4.6ポイント)」。調整後の集計が無ければ null。 */
    private String balanceUsage(BalanceUsage.Series series, Locale locale) {
        if (series.after().isEmpty()) {
            return null;
        }
        List<String> points = new ArrayList<>();
        if (series.before() != null) {
            points.add(labels.message("balance.usage.point.before", locale, oneDecimal(series.before())));
        }
        for (BalanceUsage.Point point : series.after()) {
            double percent = oneDecimal(point.percent());
            points.add(switch (point.kind()) {
                case DAYS_AFTER -> labels.message("balance.usage.point.days", locale, point.days(), percent);
                case NOW -> labels.message("balance.usage.point.now", locale, percent);
                case BEFORE_NEXT -> labels.message("balance.usage.point.beforeNext", locale, percent);
            });
        }
        String joined = String.join(" → ", points);
        return series.before() == null
                ? labels.message("balance.usage.seriesNoBefore", locale, joined)
                : labels.message("balance.usage.series", locale, joined, series.delta());
    }

    /** 「弱体化(4枚): 世界トップ層の使用率は平均-2.5ポイント。いちばん大きく変わったのはガーゴイルジャイアント(-5.0ポイント)」 */
    private String balanceDigest(BalanceUpdate.Kind kind, BalanceUsage.Digest digest, Locale locale) {
        String kindLabel = labels.message("balance.kind." + kind.code(), locale);
        String card = cardWithForm(digest.largest(), locale);
        return digest.cards() == 1
                ? labels.message("balance.digest.single", locale, kindLabel, card, digest.largestDelta())
                : labels.message("balance.digest", locale, kindLabel, digest.cards(), digest.averageDelta(), card,
                        digest.largestDelta());
    }

    /** 暫定版の「弱体化(7枚): 世界トップ層で今いちばん使われているのはアイスウィザード(ヒーロー)(4.1%)」 */
    private String balanceLeader(BalanceUpdate.Kind kind, BalanceUsage.Leader leader, Locale locale) {
        String kindLabel = labels.message("balance.kind." + kind.code(), locale);
        String card = cardWithForm(leader.mostUsed(), locale);
        return leader.cards() == 1
                ? labels.message("balance.leader.single", locale, kindLabel, card, leader.percent())
                : labels.message("balance.leader", locale, kindLabel, leader.cards(), card, leader.percent());
    }

    private String cardWithForm(BalanceUsage.Key key, Locale locale) {
        String name = labels.cardName(key.card(), locale);
        String formLabel = formLabel(key.form(), locale);
        return formLabel == null ? name : labels.message("balance.digest.cardForm", locale, name, formLabel);
    }

    /** 「ダメージ: 232 → 215(-8%)」。数値の無い変更は項目の文言だけ。 */
    private String balanceLine(BalanceUpdate.Change change, Locale locale) {
        String stat = labels.message("balance.stat." + change.stat(), locale);
        if (!change.hasValues()) {
            return stat;
        }
        String values = balanceValue(change.before(), labels, locale) + " → "
                + balanceValue(change.after(), labels, locale);
        return change.percent() == null
                ? labels.message("balance.line", locale, stat, values)
                : labels.message("balance.line.percent", locale, stat, values, change.percent());
    }

    /**
     * 末尾の s は秒、tiles はマス、% は割合、x2 は回数(「179×2」。2回当たる攻撃)。
     * TID_ で始まる値は数ではなくゲームの言葉(移動速度の「おそい」など。カード詳細のステータスと同じ語)。
     * 分と秒は、公式の記事が "1m 33s" と書いたときだけ 1m33s と写して「1分33秒」にする。"76s" と書いた回(2026年12月)もあるので、
     * 秒だけの値は60秒以上でもそのまま出す。
     */
    static String balanceValue(String raw, LabelResolver labels, Locale locale) {
        Optional<String> word = balanceWordKey(raw);
        if (word.isPresent()) {
            return labels.message(word.get(), locale);
        }
        // "0.5tiles" も s で終わるので、秒より先に見る。
        if (raw.endsWith(TILES)) {
            return labels.message("balance.unit.tiles", locale,
                    new BigDecimal(raw.substring(0, raw.length() - TILES.length())));
        }
        ULocale uLocale = ULocale.forLocale(locale);
        if (raw.endsWith("%")) {
            com.ibm.icu.text.NumberFormat percent = com.ibm.icu.text.NumberFormat.getPercentInstance(uLocale);
            percent.setMaximumFractionDigits(2);
            return percent.format(new BigDecimal(raw.substring(0, raw.length() - 1)).movePointLeft(2));
        }
        Matcher times = TIMES.matcher(raw);
        if (times.matches()) {
            return balanceValue(times.group(1), labels, locale) + "×" + times.group(2);
        }
        if (!raw.endsWith("s")) {
            return com.ibm.icu.text.NumberFormat.getInstance(uLocale).format(new BigDecimal(raw));
        }
        // 日本語は一番短い書式だと「1.5s」になるので、ゲーム内と同じ「1.5秒」になる書式にして、ICUが入れる空白を詰める。
        boolean japanese = locale.getLanguage().equals(Locale.JAPANESE.getLanguage());
        MeasureFormat format = MeasureFormat.getInstance(uLocale,
                japanese ? MeasureFormat.FormatWidth.SHORT : MeasureFormat.FormatWidth.NARROW);
        Matcher minutes = MINUTES_SECONDS.matcher(raw);
        String formatted = minutes.matches()
                ? format.formatMeasures(new Measure(new BigDecimal(minutes.group(1)), MeasureUnit.MINUTE),
                        new Measure(new BigDecimal(minutes.group(2)), MeasureUnit.SECOND))
                : format.format(new Measure(new BigDecimal(raw.substring(0, raw.length() - 1)), MeasureUnit.SECOND));
        return japanese ? formatted.replaceAll("\\s", "") : formatted;
    }

    /** 数でない値(TID_SPEED_2 など)の文言のキー。カードのステータスの値の言葉と同じ stat.&lt;TID&gt; を使う。数の値なら空。 */
    static Optional<String> balanceWordKey(String raw) {
        return GAME_TEXT_ID.matcher(raw).matches() ? Optional.of("stat." + raw) : Optional.empty();
    }

    /**
     * 画像は通常の姿を出す(限界突破の絵は使わない)。スキルのコストの問題だけ、ヒーローのスキルはヒーローの姿で出す。
     * コストの水滴は答えになるので重ねない。
     */
    public QuizView toQuiz(DailyQuiz quiz, Map<Integer, CardsResponse.Card> cards, CardStats stats, Locale locale) {
        List<QuizView.Question> questions = quiz.questions().stream()
                .map(question -> switch (question) {
                    case QuizQuestion.Elixir elixir -> toElixirQuestion(elixir, cards.get(elixir.cardId()), stats, locale);
                    case QuizQuestion.HpOrder hpOrder -> toHpOrderQuestion(hpOrder, cards, stats, locale);
                    case QuizQuestion.SpellKill spellKill -> toSpellQuestion(spellKill, cards, stats, locale);
                    case QuizQuestion.AbilityCost ability -> toAbilityQuestion(ability, cards.get(ability.cardId()), locale);
                    case QuizQuestion.Hits hits -> toHitsQuestion(hits, cards, stats, locale);
                })
                .toList();
        List<String> leads = quiz.questions().stream()
                .map(QuizQuestion::type)
                .distinct()
                .sorted()
                .map(type -> labels.message("quiz." + type.code() + ".lead", locale))
                .toList();
        List<Integer> sizes = DailyQuiz.SIZES.stream().filter(size -> size <= questions.size()).toList();
        return new QuizView(quiz.date().toString(), quiz.number(),
                toQuizRound(new DailyQuiz.Round(quiz.date(), quiz.number()), locale), leads, sizes, questions);
    }

    /** 「第7回(2026年11月2日)」。 */
    public String toQuizRound(DailyQuiz.Round round, Locale locale) {
        return labels.message("quiz.round", locale, round.number(), IcuDates.day(round.date()));
    }

    /**
     * 地上に出すと別のコストになるカード(スピリットエンプレス)は、2つの形を別のカードとして出す。問題文でどちらの形かを
     * 言い、答えた後にもう一方の形のコストを添える。文言は形ごとの英語名で引き、無ければ共通の問題文にして何も添えない。
     */
    private QuizView.Question toElixirQuestion(QuizQuestion.Elixir question, CardsResponse.Card card, CardStats stats,
            Locale locale) {
        String type = question.type().code();
        String name = card == null ? null : card.name();
        CardIcon icon = normalIcon(card);
        String prompt = null;
        String note = null;
        if (name != null) {
            OptionalInt groundElixir = stats.groundElixir(name);
            Integer otherCost = question.ground() ? card.elixirCost()
                    : groundElixir.isPresent() ? Integer.valueOf(groundElixir.getAsInt()) : null;
            if (question.ground()) {
                icon = cardImages.groundIcon(name);
                name = CardStats.groundCard(name);
            }
            prompt = labels.optionalMessage("quiz." + type + ".prompt." + name, locale);
            note = otherCost == null ? null : labels.optionalMessage("quiz." + type + ".note." + name, locale, otherCost);
        }
        String key = question.cardId() + (question.ground() ? "g" : "");
        return new QuizView.Question(key, type,
                prompt != null ? prompt : labels.message("quiz." + type + ".prompt", locale), note,
                List.of(new QuizView.Card(question.cardId(), labels.cardName(name, locale), url(icon, CardIcon::large),
                        null, null)),
                question.choices().stream().map(String::valueOf).toList(), String.valueOf(question.answer()), null);
    }

    /**
     * スキルのコストの問題。問題文でスキル名を言い(ability.<英語名>。10言語)、画像はヒーローのスキルならヒーローの姿、
     * チャンピオンのスキルなら通常の姿にする。
     */
    private QuizView.Question toAbilityQuestion(QuizQuestion.AbilityCost question, CardsResponse.Card card,
            Locale locale) {
        String type = question.type().code();
        String name = card == null ? null : card.name();
        CardsResponse.Card.IconUrls icons = card == null ? null : card.iconUrls();
        CardIcon icon = icons == null ? null
                : question.champion() ? normalIcon(card) : cardImages.formIcon(name, CardForm.HERO, icons.heroMedium());
        String abilityName = name == null ? "" : labels.message("ability." + name, locale);
        String prompt = labels.message("quiz." + type + ".prompt", locale, abilityName);
        // 結果の「間違えた問題」で、カード自体のエリクサーの問題と見分けられるよう、カード名の下にスキル名を添える
        return new QuizView.Question(type + ":" + question.cardId(), type, prompt, null,
                List.of(new QuizView.Card(question.cardId(), labels.cardName(name, locale), url(icon, CardIcon::large),
                        null, name == null ? null : abilityName)),
                question.choices().stream().map(String::valueOf).toList(), String.valueOf(question.answer()), null);
    }

    private QuizView.Question toHpOrderQuestion(QuizQuestion.HpOrder question, Map<Integer, CardsResponse.Card> cards,
            CardStats stats, Locale locale) {
        String type = question.type().code();
        String key = type + ":" + hpCardKeys(question.cards());
        String answer = question.answer().stream().map(String::valueOf).collect(Collectors.joining());
        return new QuizView.Question(key, type, labels.message("quiz." + type + ".prompt", locale),
                labels.message("quiz." + type + ".note", locale),
                hpCardViews(question.cards(), cards, stats, CardIcon::thumb, locale), List.of(), answer, null);
    }

    /**
     * 呪文の問題。問題文は呪文ごとの文言(矢の雨は3回とも当たったとき、時間で削る呪文は効果時間いっぱい当てたとき)があれば
     * それを、無ければ共通の文言を使う。答えた後に呪文のダメージを添える(アースクエイクは建物へのダメージも)。
     */
    private QuizView.Question toSpellQuestion(QuizQuestion.SpellKill question, Map<Integer, CardsResponse.Card> cards,
            CardStats stats, Locale locale) {
        String type = question.type().code();
        CardsResponse.Card spell = cards.get(question.spellId());
        String name = spell == null ? null : spell.name();
        String spellName = labels.cardName(name, locale);
        String iconUrl = url(normalIcon(spell), CardIcon::thumb);
        int damage = question.damages().stream().mapToInt(Integer::intValue).min().orElse(0);
        int buildingDamage = question.damages().stream().mapToInt(Integer::intValue).max().orElse(0);
        String prompt = labels.optionalMessage("quiz." + type + ".prompt." + name, locale, spellName);
        // ヒットポイントと同じく桁区切りを入れずに出すため、数ではなく文字で渡す。
        String note = damage == buildingDamage
                ? labels.message("quiz." + type + ".note", locale, String.valueOf(damage))
                : labels.message("quiz." + type + ".note.building", locale, String.valueOf(damage),
                        String.valueOf(buildingDamage));
        String key = type + ":" + question.spellId() + ":" + hpCardKeys(question.cards());
        String answer = question.answer().stream().map(String::valueOf).collect(Collectors.joining());
        return new QuizView.Question(key, type,
                prompt != null ? prompt : labels.message("quiz." + type + ".prompt", locale, spellName), note,
                hpCardViews(question.cards(), cards, stats, CardIcon::thumb, locale), List.of(), answer,
                new QuizView.Card(question.spellId(), spellName, iconUrl, String.valueOf(damage), null));
    }

    /**
     * 「何発で倒せる?」。cards は攻撃するカードと倒されるカードの2枚で、value はそれぞれ1発のダメージとヒットポイント
     * (答えた後に出す)。何体も出るカードが攻撃する側なら「1体の攻撃」と、倒される側には並べ替えと同じ注釈を添える。
     * 倒される側が建物なら、時間で減る分は数えないと答えた後に断る。
     */
    private QuizView.Question toHitsQuestion(QuizQuestion.Hits question, Map<Integer, CardsResponse.Card> cards,
            CardStats stats, Locale locale) {
        String type = question.type().code();
        CardsResponse.Card attacker = cards.get(question.attackerId());
        String attackerName = attacker == null ? null : attacker.name();
        String attackerIcon = url(normalIcon(attacker), CardIcon::large);
        String attackerCondition = attackerName != null && stats.has(attackerName, CardStats.COUNT)
                ? labels.message("quiz." + type + ".condition.perUnit", locale) : null;
        QuizView.Card attackerView = new QuizView.Card(question.attackerId(), labels.cardName(attackerName, locale),
                attackerIcon, String.valueOf(question.damage()), attackerCondition);
        QuizView.Card defenderView = hpCardViews(List.of(question.defender()), cards, stats, CardIcon::large, locale)
                .getFirst();
        CardsResponse.Card defender = cards.get(question.defender().id());
        boolean building = defender != null && stats.has(defender.name(), CardStats.LIFETIME);
        String note = labels.message("quiz." + type + (building ? ".note.building" : ".note"), locale,
                String.valueOf(question.damage()), String.valueOf(question.defender().health()));
        String key = type + ":" + question.attackerId() + "-" + question.defender().id();
        return new QuizView.Question(key, type,
                labels.message("quiz." + type + ".prompt", locale, attackerView.name(), defenderView.name()), note,
                List.of(attackerView, defenderView), question.choices().stream().map(String::valueOf).toList(),
                String.valueOf(question.answer()), null);
    }

    /** 並べ替えと呪文の問題の候補。カードの名前と画像で出し、どの姿のヒットポイントかを注釈で添える。 */
    private List<QuizView.Card> hpCardViews(List<QuizQuestion.HpCard> hpCards, Map<Integer, CardsResponse.Card> cards,
            CardStats stats, Function<CardIcon, String> size, Locale locale) {
        return hpCards.stream()
                .map(hpCard -> {
                    CardsResponse.Card card = cards.get(hpCard.id());
                    String name = card == null ? null : card.name();
                    return new QuizView.Card(hpCard.id(), labels.cardName(name, locale), url(normalIcon(card), size),
                            String.valueOf(hpCard.health()),
                            name == null ? null : hpCondition(name, hpCard.unit(), stats, locale));
                })
                .toList();
    }

    private static String hpCardKeys(List<QuizQuestion.HpCard> hpCards) {
        return hpCards.stream()
                .map(hpCard -> hpCard.id() + (hpCard.unit() == null ? "" : "." + hpCard.unit()))
                .collect(Collectors.joining("-"));
    }

    /**
     * ヒットポイントがどの姿の値かの注釈。別のユニットや姿が出るカード(ステルスブッシュの草とステルスゴブリンなど)は
     * カードごとの文言(quiz.hp.condition.<英語名>)で言う。何体も出る・シールドがあるだけのカードは、ステータスの
     * 「同時出撃数」「シールドのヒットポイント」の行から共通の文言にする。どれも当てはまらなければ null。
     * カードとは別に出すユニット(unit。ゴブリンシュタインのモンスターなど)は、カードの名前で出すので、どのユニットかを
     * 必ず注釈で言う(quiz.hp.condition.<英語名>.<unit>)。
     */
    private String hpCondition(String card, String unit, CardStats stats, Locale locale) {
        if (unit != null) {
            return labels.message("quiz.hp.condition." + card + "." + unit, locale);
        }
        String special = labels.optionalMessage("quiz.hp.condition." + card, locale);
        if (special != null) {
            return special;
        }
        boolean perUnit = stats.has(card, CardStats.COUNT);
        boolean shield = stats.has(card, CardStats.SHIELD_HEALTH);
        if (perUnit && shield) {
            return labels.message("quiz.hp.condition.perUnitWithoutShield", locale);
        }
        if (perUnit) {
            return labels.message("quiz.hp.condition.perUnit", locale);
        }
        return shield ? labels.message("quiz.hp.condition.withoutShield", locale) : null;
    }

    private static double oneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    /** 地上のコストは公式APIに無いので、ゲームの画面から読み取ったステータス(stats)から出す。 */
    public CardDetailView toCardDetail(CardsResponse.Card card, CardStats stats, Locale locale) {
        CardsResponse.Card.IconUrls icons = card.iconUrls();
        OptionalInt groundElixir = stats.groundElixir(card.name());
        CardDetailView.Ground ground = groundElixir.isEmpty() ? null
                : new CardDetailView.Ground(labels.cardName(CardStats.groundCard(card.name()), locale),
                        url(cardImages.groundIcon(card.name()), CardIcon::large), groundElixir.getAsInt());
        return new CardDetailView(
                card.id(),
                labels.cardName(card.name(), locale),
                card.name(),
                url(normalIcon(card), CardIcon::large),
                url(cardImages.formIcon(card.name(), CardForm.EVOLUTION,
                        icons == null ? null : icons.evolutionMedium()), CardIcon::large),
                url(cardImages.formIcon(card.name(), CardForm.HERO, icons == null ? null : icons.heroMedium()),
                        CardIcon::large),
                ground,
                labels.rarity(card.rarity(), locale),
                card.elixirCost(),
                CardLevel.inGame(1, card.maxLevel()),
                CardLevel.inGame(card.maxLevel(), card.maxLevel()));
    }

    /**
     * 載っていないカード(タワーユニットなど)は null(欄ごと出さない)。公式の訳が無い項目は日本語の画面にだけ出す
     * (項目名は日本語の画面の表記そのままなので、データに直接書いてある)。
     * 地上の形(スピリットエンプレス（地上）)はゲームでは別のカードなので、その名前を見出しにして通常の次に並べる。
     */
    public CardStatsView toCardStats(CardStats stats, String card, Locale locale) {
        return toCardStats(stats, null, card, locale);
    }

    /**
     * cardAbility はそのカードのヒーローかチャンピオンのスキル(無ければ null)。あればスキルの欄の見出しをスキル名
     * (「猛吹雪(ヒーロー)」「ロイヤルレスキュー(スキル)」)にし、先頭に発動に払うエリクサーの行を出す。
     */
    public CardStatsView toCardStats(CardStats stats, CardAbility cardAbility, String card, Locale locale) {
        List<CardStats.Row> rows = stats.of(card);
        if (rows.isEmpty()) {
            return null;
        }
        Map<CardStats.Form, List<CardStatsView.Row>> byForm = new LinkedHashMap<>();
        for (CardStats.Form form : CardStats.Form.values()) {
            byForm.put(form, new ArrayList<>());
        }
        List<CardStatsView.Row> ground = new ArrayList<>();
        boolean anyReduction = addStatsRows(rows, row -> byForm.get(row.form()), locale);
        anyReduction |= addStatsRows(stats.of(CardStats.groundCard(card)), row -> ground, locale);
        String ability = labels.message("stat.TID_ABILITY", locale);
        List<CardStatsView.Section> sections = new ArrayList<>();
        addStatsSection(sections, null, null, byForm.get(CardStats.Form.NORMAL));
        // 名前は地上の形があるときだけ引く(無いカードの名前を引くと、訳が無いという警告がログに出る)
        addStatsSection(sections, ground.isEmpty() ? null : labels.cardName(CardStats.groundCard(card), locale), null,
                ground);
        String abilityName = cardAbility == null ? null : labels.message("ability." + card, locale);
        if (cardAbility != null) {
            String cost = String.valueOf(cardAbility.cost());
            byForm.get(cardAbility.champion() ? CardStats.Form.CHAMPION : CardStats.Form.HERO)
                    .addFirst(new CardStatsView.Row(labels.message("card.elixirCost", locale), cost, cost));
        }
        addStatsSection(sections, cardAbility != null && cardAbility.champion()
                ? labels.message("cardStats.section.hero", locale, abilityName, ability) : ability, null,
                byForm.get(CardStats.Form.CHAMPION));
        addStatsSection(sections, labels.message("card.evolution", locale),
                labels.message("cardStats.evolution.lead", locale), byForm.get(CardStats.Form.EVOLUTION));
        addStatsSection(sections, labels.message("cardStats.section.hero", locale,
                cardAbility != null && !cardAbility.champion() ? abilityName : ability,
                labels.message("card.hero", locale)), null, byForm.get(CardStats.Form.HERO));
        String notice = stats.readAtLevel11(card) ? "cardStats.notice.readAtLevel11" : "cardStats.notice";
        return new CardStatsView(labels.message(notice, locale, IcuDates.day(stats.asOf(card)),
                labels.message("stat.TID_BUTTON_TOURNAMENT_LEVEL", locale)),
                anyReduction ? labels.message("cardStats.towerReduction.notice", locale,
                        labels.message("stat.TID_SPELL_ATTRIBUTE_TOWER_DAMAGE", locale)) : null,
                sections);
    }

    /**
     * 1枚のカードの行を、target が返す欄に足す。タワーへのダメージに減る割合を添えた行があれば true。
     * 地上のエリクサーは画面の上の欄でカードのコストと並べるので、ここには出さない。
     */
    private boolean addStatsRows(List<CardStats.Row> rows, Function<CardStats.Row, List<CardStatsView.Row>> target,
            Locale locale) {
        boolean anyReduction = false;
        for (CardStats.Row row : rows) {
            if (!row.shownIn(locale.getLanguage()) || row.labelKey().equals(CardStats.GROUND_ELIXIR)) {
                continue;
            }
            String label = row.labelKey().startsWith("=") ? row.labelKey().substring(1)
                    : labels.message(row.labelKey(), locale);
            String level16 = statValue(row.level16(), locale);
            String level11 = statValue(row.level11(), locale);
            OptionalInt reduction = CardStats.towerDamageReduction(row, rows);
            if (reduction.isPresent()) {
                anyReduction = true;
                // ゲームがヒーローの能力で使う「タワーへのダメージ -50%」と同じく、減る割合で添える
                String percent = percentFormat(0, locale).format(-reduction.getAsInt() / 100.0);
                level16 = labels.message("cardStats.towerReduction", locale, level16, percent);
                level11 = level11 == null ? null
                        : labels.message("cardStats.towerReduction", locale, level11, percent);
            }
            target.apply(row).add(new CardStatsView.Row(label, level16, level11));
        }
        return anyReduction;
    }

    private static void addStatsSection(List<CardStatsView.Section> sections, String heading, String lead,
            List<CardStatsView.Row> rows) {
        if (!rows.isEmpty()) {
            sections.add(new CardStatsView.Section(heading, lead, rows));
        }
    }

    /**
     * cards/stats.tsv の値を表示言語に合わせる。{@code {s:1.8}} は秒(ゲームの表記 "1.8sec"・"1.8秒")、
     * {@code {t:キー}} は言葉("空中/地上" など)。小数点も言語に合わせる(ドイツ語などは "6,5")。
     */
    String statValue(String raw, Locale locale) {
        if (raw == null) {
            return null;
        }
        Matcher m = STAT_TOKEN.matcher(raw);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(localizeDecimals(raw.substring(last, m.start()), locale));
            out.append(m.group(1).equals("s")
                    ? labels.message("stat.TID_VALUE_SECONDS", locale, decimal(m.group(2), locale))
                    : labels.message(m.group(2), locale));
            last = m.end();
        }
        return out.append(localizeDecimals(raw.substring(last), locale)).toString();
    }

    private static String localizeDecimals(String text, Locale locale) {
        Matcher m = DECIMAL.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement(decimal(m.group(), locale)));
        }
        return m.appendTail(out).toString();
    }

    private static NumberFormat percentFormat(int fractionDigits, Locale locale) {
        NumberFormat format = NumberFormat.getPercentInstance(locale);
        format.setMinimumFractionDigits(fractionDigits);
        format.setMaximumFractionDigits(fractionDigits);
        return format;
    }

    private static String decimal(String number, Locale locale) {
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(2);
        return format.format(new BigDecimal(number));
    }

    /**
     * 一緒に使われるカードの名前・画像はカード一覧から引く。一覧に無いID(集計後に削除されたカードなど)は出さない。
     */
    public CardUsageView toCardUsage(CardUsage usage, int cardId, Map<Integer, CardsResponse.Card> cardsById,
            Locale locale) {
        CardUsage.Usage card = usage.usageOf(cardId);
        List<CardUsageView.PartnerView> partners = card.partners().stream()
                .filter(partner -> cardsById.containsKey(partner.cardId()))
                .map(partner -> {
                    CardsResponse.Card c = cardsById.get(partner.cardId());
                    return new CardUsageView.PartnerView(c.id(), labels.cardName(c.name(), locale),
                            url(normalIcon(c), CardIcon::thumb), partner.percent());
                })
                .toList();
        return new CardUsageView(
                oneDecimal(card.percent()),
                card.users(),
                card.sampleSize(),
                card.rank() == 0 ? null : card.rank(),
                card.rankedOf(),
                timeFormatter.instant(usage.collectedAt(), locale),
                topDecksSeasonNotice(usage.finishedSeason(), locale),
                partners);
    }

    /** デッキ集計を前のシーズンの最終順位の上位で集めたときの断り書き。今シーズンのランキングで集めたときは null。 */
    public String topDecksSeasonNotice(YearMonth finishedSeason, Locale locale) {
        return finishedSeason == null ? null
                : labels.message("topDecks.finishedSeason", locale, IcuDates.month(finishedSeason));
    }

    /**
     * 集計ファイルにはカードIDとレベルしか無いので、名前・画像・エリクサーはカード一覧から引く。
     * 一覧に無いID(集計後に削除されたカードなど)は、名前の代わりにIDを出す。
     */
    public TopPlayerDeckView toTopPlayerDeck(TopDecks.SampledDeck deck, Map<Integer, CardsResponse.Card> cardsById,
            Locale locale) {
        TopDecks.Player player = deck.player();
        List<CardView> cards = sampledCards(deck, cardsById, true, locale);
        return new TopPlayerDeckView(player.rank(), player.name(), Tags.toPathSegment(player.tag()), player.rating(),
                cards, sampledSupportCards(deck, cardsById, true, locale),
                deckMeta(deck.cardIds(), deck.towerTroopId(), cardsById,
                        toNullable(Deck.averageLevel(player.levels()))));
    }

    /** 人気のデッキ。レベルは人ごとに違うので出さない(平均レベルも)。 */
    public PopularDeckView toPopularDeck(PopularDeck popular, Map<Integer, CardsResponse.Card> cardsById,
            Locale locale) {
        TopDecks.SampledDeck deck = popular.best();
        TopDecks.Player player = deck.player();
        return new PopularDeckView(popular.players(), player.rank(), player.name(), Tags.toPathSegment(player.tag()),
                sampledCards(deck, cardsById, false, locale), sampledSupportCards(deck, cardsById, false, locale),
                deckMeta(deck.cardIds(), deck.towerTroopId(), cardsById, null), deck.cardIds());
    }

    /**
     * 区切りは表示する(四捨五入した)勝率の目安で決める。49.6%のデッキが「50%」と出ているのに区切りの下に来ないように。
     * decks は目安の高い順なので、表示する値も下がっていく。
     */
    public List<WinRateDeckView> toWinRateDecks(List<DeckWinRates.DeckRecord> decks,
            Map<Integer, CardsResponse.Card> cardsById, Locale locale) {
        List<WinRateDeckView> views = new ArrayList<>();
        boolean dividerShown = false;
        for (DeckWinRates.DeckRecord deck : decks) {
            boolean firstBelowHalf = !dividerShown && deck.estimatedWinRatePercent() < 50;
            dividerShown |= firstBelowHalf;
            views.add(toWinRateDeck(deck, cardsById, firstBelowHalf, locale));
        }
        return views;
    }

    private WinRateDeckView toWinRateDeck(DeckWinRates.DeckRecord deck, Map<Integer, CardsResponse.Card> cardsById,
            boolean firstBelowHalf, Locale locale) {
        List<CardView> cards = new ArrayList<>();
        for (int i = 0; i < deck.cardIds().size(); i++) {
            int id = deck.cardIds().get(i);
            cards.add(toCardView(id, cardsById.get(id), 0, deck.formAt(i), false, locale));
        }
        List<CardView> supportCards = deck.towerTroopId() == null ? List.of()
                : List.of(toCardView(deck.towerTroopId(), cardsById.get(deck.towerTroopId()), 0, CardForm.NORMAL,
                        true, locale));
        DeckMetaView meta = deckMeta(deck.cardIds(), deck.towerTroopId(), cardsById, null);
        DeckWinRates.TopPlayer top = deck.top();
        return new WinRateDeckView(deck.estimatedWinRatePercent(), deck.battles(), deck.wins(), deck.players(),
                top == null ? null : new WinRateDeckView.TopPlayerView(top.rank(), top.name(),
                        Tags.toPathSegment(top.tag())),
                cards, supportCards, meta, firstBelowHalf);
    }

    private List<CardView> sampledCards(TopDecks.SampledDeck deck, Map<Integer, CardsResponse.Card> cardsById,
            boolean withLevels, Locale locale) {
        TopDecks.Player player = deck.player();
        List<CardView> cards = new ArrayList<>();
        for (int i = 0; i < deck.cardIds().size(); i++) {
            int id = deck.cardIds().get(i);
            int level = withLevels && i < player.levels().size() ? player.levels().get(i) : 0;
            cards.add(toCardView(id, cardsById.get(id), level, player.formAt(i), false, locale));
        }
        return cards;
    }

    private List<CardView> sampledSupportCards(TopDecks.SampledDeck deck,
            Map<Integer, CardsResponse.Card> cardsById, boolean withLevels, Locale locale) {
        Integer towerLevel = deck.player().towerLevel();
        return deck.towerTroopId() == null ? List.of()
                : List.of(toCardView(deck.towerTroopId(), cardsById.get(deck.towerTroopId()),
                        withLevels && towerLevel != null ? towerLevel : 0, CardForm.NORMAL, true, locale));
    }

    /** コストは公式APIのカード一覧で引く(一覧に無いカードは null)。 */
    private static DeckMetaView deckMeta(List<Integer> cardIds, Integer towerTroopId,
            Map<Integer, CardsResponse.Card> cardsById, Double averageLevel) {
        List<Integer> elixirCosts = cardIds.stream()
                .map(id -> cardsById.get(id) == null ? null : cardsById.get(id).elixirCost())
                .toList();
        return deckMeta(cardIds, towerTroopId, elixirCosts, averageLevel);
    }

    private static DeckMetaView deckMeta(List<Integer> cardIds, Integer towerTroopId, List<Integer> elixirCosts,
            Double averageLevel) {
        OptionalInt cycle = Deck.fourCardCycle(elixirCosts);
        return new DeckMetaView(toNullable(Deck.averageElixir(elixirCosts)),
                cycle.isPresent() ? cycle.getAsInt() : null, averageLevel,
                Deck.copyUrl(cardIds, towerTroopId).orElse(null));
    }

    /** 同じ8枚がいなければ「〇〇以外の7枚が同じ」のように、違うカードの名前を添える。 */
    public SimilarDecksView toSimilarDecks(SimilarDecks similar, List<Integer> deck,
            Map<Integer, CardsResponse.Card> cardsById, Locale locale) {
        String text;
        if (similar.sharedCards() == Deck.SIZE) {
            text = labels.message("deck.similar.same", locale, similar.sampleSize(), similar.players());
        } else {
            List<String> others = deck.stream()
                    .filter(id -> !similar.cardIds().contains(id))
                    .map(id -> cardsById.containsKey(id) ? labels.cardName(cardsById.get(id).name(), locale)
                            : String.valueOf(id))
                    .toList();
            text = labels.message("deck.similar.partial", locale, similar.sampleSize(), similar.players(),
                    similar.sharedCards(), ListFormatter.getInstance(ULocale.forLocale(locale)).format(others));
        }
        return new SimilarDecksView(text, similar.cardIds(), similar.selfExcluded());
    }

    /** 記録の間がこれより空いたら、線を切る(ランキングに載っていなかった間と、記録が止まっていた間)。 */
    static final Duration RANK_HISTORY_GAP = Duration.ofMinutes(90);

    /** @param history 2点以上 */
    public RankHistoryView toRankHistory(SeasonRankLog.History history, Locale locale) {
        List<SeasonRankLog.Point> points = history.points();
        long from = points.getFirst().at().getEpochSecond();
        long to = points.getLast().at().getEpochSecond();
        RankAxis axis = rankAxis(points.stream().mapToInt(SeasonRankLog.Point::rank).min().orElseThrow(),
                points.stream().mapToInt(SeasonRankLog.Point::rank).max().orElseThrow());
        int top = axis.top();
        int bottom = axis.bottom();
        int step = axis.step();

        List<String> segments = new ArrayList<>();
        StringBuilder segment = new StringBuilder();
        SeasonRankLog.Point previous = null;
        int inSegment = 0;
        for (SeasonRankLog.Point point : points) {
            if (previous != null && Duration.between(previous.at(), point.at()).compareTo(RANK_HISTORY_GAP) > 0) {
                segments.add(closeSegment(segment, inSegment));
                segment.setLength(0);
                inSegment = 0;
            }
            String xy = svgCoordinate(ratio(point.at().getEpochSecond(), from, to)) + ","
                    + svgCoordinate(ratio(point.rank(), top, bottom));
            segment.append(inSegment == 0 ? "" : " ").append(xy);
            inSegment++;
            previous = point;
        }
        segments.add(closeSegment(segment, inSegment));

        List<Integer> tickRanks = new ArrayList<>(List.of(top));
        for (int rank = (top / step + 1) * step; rank <= bottom; rank += step) {
            tickRanks.add(rank);
        }
        NumberFormat numberFormat = NumberFormat.getIntegerInstance(locale);
        List<RankHistoryView.Tick> yTicks = tickRanks.stream()
                .map(rank -> new RankHistoryView.Tick(percent(ratio(rank, top, bottom)),
                        svgCoordinate(ratio(rank, top, bottom)), numberFormat.format(rank)))
                .toList();

        DateFormat dayFormat = DateFormat.getInstanceForSkeleton("Md", ULocale.forLocale(locale));
        dayFormat.setTimeZone(TimeZone.GMT_ZONE);
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate day = LocalDate.ofInstant(points.getFirst().at(), ZoneOffset.UTC).plusDays(1);
                !day.atStartOfDay(ZoneOffset.UTC).toInstant().isAfter(points.getLast().at()); day = day.plusDays(1)) {
            days.add(day);
        }
        int every = Math.max(1, (days.size() + RANK_HISTORY_MAX_DAY_TICKS - 1) / RANK_HISTORY_MAX_DAY_TICKS);
        List<RankHistoryView.Tick> xTicks = new ArrayList<>();
        for (int i = days.size() - 1; i >= 0; i -= every) {
            Instant midnight = days.get(i).atStartOfDay(ZoneOffset.UTC).toInstant();
            double x = ratio(midnight.getEpochSecond(), from, to);
            xTicks.addFirst(new RankHistoryView.Tick(percent(x), svgCoordinate(x),
                    dayFormat.format(Date.from(midnight))));
        }

        SeasonRankLog.Point last = points.getLast();
        SeasonRankLog.Point best = points.stream().min(Comparator.comparingInt(SeasonRankLog.Point::rank)).orElseThrow();
        double endY = ratio(last.rank(), top, bottom);
        StringBuilder json = new StringBuilder("[");
        for (SeasonRankLog.Point point : points) {
            json.append(json.length() == 1 ? "" : ",").append('[').append(point.at().getEpochSecond()).append(',')
                    .append(point.rank()).append(',').append(point.rating()).append(']');
        }
        json.append(']');
        String bestDay = dayFormat.format(Date.from(best.at()));
        // シーズン開始直後の少ない人数の中での順位は、そのままだと実際より良く見えるので、当時の人数を添える
        String bestLabel = best.rankingIncomplete()
                ? labels.message("rankHistory.bestEarly", locale, best.rank(), bestDay, best.ranked())
                : labels.message("rankHistory.best", locale, best.rank(), bestDay);
        String endLabel = history.listedNow()
                ? labels.message("player.ranked.rank", locale, last.rank())
                : labels.message("rankHistory.lastListed", locale, last.rank(), dayFormat.format(Date.from(last.at())));
        return new RankHistoryView(segments, yTicks, xTicks, percent(1.0), percent(endY), endLabel, endY < 0.2, bestLabel,
                json.toString(), labels.message("rankHistory.point", locale, "{rank}", "{rating}"), top, bottom);
    }

    static final int RANK_HISTORY_MAX_DAY_TICKS = 6;

    /** 縦軸の上端・下端の順位と目盛りの間隔。 */
    record RankAxis(int top, int bottom, int step) {
    }

    /**
     * 目盛りが3〜5本ほどになるよう、間隔を1・2・5の10のべき乗倍から選ぶ。
     * 上端は1位か間隔の倍数、下端は間隔の倍数にそろえる。
     */
    static RankAxis rankAxis(int best, int worst) {
        int step = 1;
        while ((worst - best) / (double) step > 4) {
            int magnitude = step;
            step = switch (Integer.toString(step).charAt(0)) {
                case '1' -> magnitude * 2;
                case '2' -> magnitude / 2 * 5;
                default -> magnitude * 2;
            };
        }
        int top = Math.max(1, best / step * step);
        int bottom = (worst + step - 1) / step * step;
        if (bottom <= top) {
            bottom = top + step;
        }
        return new RankAxis(top, bottom, step);
    }

    private static double ratio(double value, double from, double to) {
        return to == from ? 0 : (value - from) / (to - from);
    }

    private static String percent(double ratio) {
        return String.format(Locale.ROOT, "%.2f", ratio * 100);
    }

    private static String svgCoordinate(double ratio) {
        return String.format(Locale.ROOT, "%.1f", ratio * 1000);
    }

    /** 1点だけの区間は、同じ点を2つ並べる(線の端の丸で点として見える)。 */
    private static String closeSegment(StringBuilder segment, int points) {
        return points == 1 ? segment + " " + segment : segment.toString();
    }

    private CardView toCardView(int id, CardsResponse.Card card, int level, CardForm form, boolean tower,
            Locale locale) {
        if (card == null) {
            return new CardView(id, String.valueOf(id), null, null, level, CardForm.NORMAL, null, null);
        }
        CardsResponse.Card.IconUrls icons = card.iconUrls();
        CardIcon icon = icons == null ? null
                : iconFor(card.name(), form, icons.medium(), icons.evolutionMedium(), icons.heroMedium());
        return new CardView(id, labels.cardName(card.name(), locale), url(icon, CardIcon::thumb),
                url(icon, CardIcon::mini), level, form, formLabel(form, locale),
                toElixirBadge(card.elixirCost(), tower, locale));
    }

    /** 進化・ヒーローの画像が使えない(公式の画像も代わりの画像も無い)カードは通常の画像にする。 */
    private CardIcon iconFor(String card, CardForm form, String medium, String evolution, String hero) {
        CardIcon icon = switch (form) {
            case EVOLUTION -> cardImages.formIcon(card, form, evolution);
            case HERO -> cardImages.formIcon(card, form, hero);
            case NORMAL -> null;
        };
        return icon != null ? icon : cardImages.normalIcon(card, medium);
    }

    private static String url(CardIcon icon, Function<CardIcon, String> size) {
        return icon == null ? null : size.apply(icon);
    }

    private String formLabel(CardForm form, Locale locale) {
        return switch (form) {
            case EVOLUTION -> labels.message("card.evolution", locale);
            case HERO -> labels.message("card.hero", locale);
            case NORMAL -> null;
        };
    }

    /** カードで絞り込むときの選択肢。表示言語の名前の順に並べる(漢字で始まる日本語名は読み仮名で。国名と同じ)。 */
    public List<CardOptionView> toCardOptions(Collection<CardsResponse.Card> cards, Locale locale) {
        Collator collator = Collator.getInstance(ULocale.forLocale(SupportedLanguages.displayLocale(locale)));
        return cards.stream()
                .sorted(Comparator.comparing((CardsResponse.Card card) -> labels.cardSortKey(card.name(), locale),
                        collator))
                .map(card -> new CardOptionView(card.id(), labels.cardName(card.name(), locale)))
                .toList();
    }

    /**
     * 選んだカードごとに1つずつ選択欄を出し、まだ選べる間は「＋」で開く空の欄を1つ足す。
     * 1枚も選んでいなければ、空の欄1つだけ(最初から出しておく)。
     */
    public List<DeckFilterRowView> toDeckFilterRows(List<Integer> selected, int maxCards) {
        List<DeckFilterRowView> rows = new ArrayList<>();
        for (Integer cardId : selected) {
            List<Integer> others = selected.stream().filter(id -> !id.equals(cardId)).toList();
            rows.add(new DeckFilterRowView(cardId, others, Set.copyOf(others), false));
        }
        if (selected.size() < maxCards) {
            rows.add(new DeckFilterRowView(null, selected, Set.copyOf(selected), !selected.isEmpty()));
        }
        return rows;
    }

    public String cardName(CardsResponse.Card card, Locale locale) {
        return labels.cardName(card.name(), locale);
    }

    /**
     * 画面に出せるキングタワーレベル。導入(2026-05-26のアップデート)以降ログインしていないアカウントは公式APIが0を返すが、
     * ゲーム内の最小は1なので、そのときは null にして「-」と出す(2026-09-30、育成途中の24人中9人)。
     */
    public Integer kingTowerLevel(PlayerResponse player) {
        return player.kingTowerLevel() > 0 ? player.kingTowerLevel() : null;
    }

    public PlayerProgressView toPlayerProgress(PlayerResponse player) {
        return toPlayerProgress(player, Instant.now());
    }

    PlayerProgressView toPlayerProgress(PlayerResponse player, Instant now) {
        String season = SeasonCalendar.currentSeason(now).toString();
        return new PlayerProgressView(player.trophies(), player.wins(), player.losses(),
                player.currentRank(), player.currentRankedRating(), season);
    }

    /** @param daily 本人が戦った対戦が履歴に無いときは null */
    public DailyRecordView toDailyRecord(DailyBattles daily) {
        if (daily == null) {
            return DailyRecordView.NO_BATTLES;
        }
        String battles = daily.battles().stream()
                .map(battle -> "[" + battle.at().getEpochSecond() + "," + switch (battle.result()) {
                    case WIN -> 1;
                    case LOSE -> -1;
                    case DRAW -> 0;
                } + "," + amountOf(battle.change(), TrophyChange.Kind.TROPHIES)
                        + "," + amountOf(battle.change(), TrophyChange.Kind.RATING) + "]")
                .collect(Collectors.joining(",", "[", "]"));
        return new DailyRecordView(daily.logFrom().getEpochSecond(), daily.playedTo().getEpochSecond(), battles);
    }

    private static Integer amountOf(TrophyChange change, TrophyChange.Kind kind) {
        return change != null && change.kind() == kind ? change.amount() : null;
    }

    public String toStreakLabel(WinLoseStreak streak, Locale locale) {
        return labels.message("player.streak." + streak.code(), locale, streak.count());
    }

    public CardCollectionView toCardCollection(CardCollection collection, Locale locale) {
        return new CardCollectionView(
                collection.totalCards(),
                collection.maxedCards(),
                percentOf(collection.maxedCards(), collection.totalCards()),
                collection.rarities().stream()
                        .map(r -> new CardCollectionView.RaritySummaryView(
                                labels.rarity(r.rarity(), locale),
                                r.totalCards(),
                                r.maxedCards(),
                                percentOf(r.maxedCards(), r.totalCards())))
                        .toList());
    }

    private static int percentOf(int part, int total) {
        return total == 0 ? 0 : Math.round(part * 100f / total);
    }

    public List<CardCatalogGroupView> toCardCatalog(List<CardService.CardGroup> groups, Locale locale) {
        return toCardCatalogGroups(groups, null, null, locale,
                group -> group.rarity() == null ? labels.message("cards.group.tower", locale)
                        : labels.rarity(group.rarity(), locale));
    }

    /**
     * @param groups  {@link CardService#byUsage} の結果(通常のカードの1グループと、タワーユニットのグループ)
     * @param weekAgo 増減を比べる約1週間前の集計。無ければ null(増減を出さない)
     */
    public List<CardCatalogGroupView> toCardUsageRanking(List<CardService.CardGroup> groups, CardUsage usage,
            CardUsage weekAgo, Locale locale) {
        return toCardCatalogGroups(groups, usage, weekAgo, locale,
                group -> labels.message(group.rarity() == null ? "cards.group.tower" : "cards.group.cards", locale));
    }

    private List<CardCatalogGroupView> toCardCatalogGroups(List<CardService.CardGroup> groups, CardUsage usage,
            CardUsage weekAgo, Locale locale, Function<CardService.CardGroup, String> groupName) {
        return groups.stream()
                .map(group -> {
                    boolean tower = group.rarity() == null;
                    List<CardCatalogItemView> cards = group.cards().stream()
                            .map(card -> toCatalogItem(card, tower, usage, weekAgo, locale)).toList();
                    return new CardCatalogGroupView(groupName.apply(group), cards);
                })
                .toList();
    }

    /** 使用率の増減の注記。比べた集計の日付を入れる(集計は約25時間おきなので、ちょうど7日前とは限らない)。 */
    public String usageChangeNotice(CardUsage weekAgo, Locale locale) {
        return labels.message("cards.usage.change.notice", locale, Date.from(weekAgo.collectedAt()));
    }

    /** @param usage 使用率順で出すときだけ渡す */
    private CardCatalogItemView toCatalogItem(CardsResponse.Card card, boolean tower, CardUsage usage,
            CardUsage weekAgo, Locale locale) {
        String name = labels.cardName(card.name(), locale);
        CardUsage.Usage cardUsage = usage == null ? null : usage.usageOf(card.id());
        Double percent = cardUsage == null ? null : oneDecimal(cardUsage.percent());
        RankChangeView change = percent == null || weekAgo == null ? null
                : toUsageChange(percent - oneDecimal(weekAgo.usageOf(card.id()).percent()), locale);
        return new CardCatalogItemView(card.id(), name,
                searchText(name, card.name(), labels.cardAlias(card.name(), locale)),
                url(normalIcon(card), CardIcon::thumb),
                toElixirBadge(card.elixirCost(), tower, locale), card.elixirCost(),
                percent,
                cardUsage == null || cardUsage.rank() == 0 ? null : cardUsage.rank(),
                change);
    }

    /** 画面の使用率(小数第1位)どうしの差なので、表示どおりに引き算した値と合う。 */
    private RankChangeView toUsageChange(double points, Locale locale) {
        double rounded = oneDecimal(points);
        if (rounded > 0) {
            return new RankChangeView(labels.message("cards.usage.change.up", locale, rounded),
                    labels.message("cards.usage.change.upLabel", locale, rounded), Trend.UP.cssClass());
        }
        if (rounded < 0) {
            return new RankChangeView(labels.message("cards.usage.change.down", locale, -rounded),
                    labels.message("cards.usage.change.downLabel", locale, -rounded), Trend.DOWN.cssClass());
        }
        return new RankChangeView(labels.message("cards.usage.change.same", locale),
                labels.message("cards.usage.change.sameLabel", locale), Trend.SAME.cssClass());
    }

    private static String searchText(String name, String englishName, String alias) {
        return alias == null ? name + " " + englishName : name + " " + englishName + " " + alias;
    }

    /**
     * タワーユニットはエリクサーを払わないのでバッジを出さない。
     * 鏡のようにコストが固定でないカードは、ゲーム内と同じく "?" を出す(何も出さないと表示漏れに見えるため)。
     */
    private ElixirBadgeView toElixirBadge(Integer cost, boolean tower, Locale locale) {
        if (tower) {
            return null;
        }
        if (cost == null) {
            return new ElixirBadgeView("?", labels.message("cards.elixir.variable", locale));
        }
        return new ElixirBadgeView(String.valueOf(cost), labels.message("cards.elixir", locale, cost));
    }

    /** matchups は世界上位どうしの対戦の集計(苦手カードから相性へつなぐかの判定に使う)。まだ無ければ null。 */
    public BattleStatsView toStats(PlayerBattleStats stats, CardMatchups matchups, Locale locale) {
        return new BattleStatsView(stats.total(), stats.wins(), stats.losses(), stats.draws(), stats.winRatePercent(),
                stats.friendlyExcluded(),
                stats.boatDefenseExcluded(), stats.cardRanking(), toPerformances(stats.favoriteCards(), null, locale),
                toPerformances(stats.weakCards(), matchups, locale));
    }

    /** top は世界上位どうしのランク戦の消費漏れ。まだ集めていなければ null。 */
    public ElixirLeakView toElixirLeak(ElixirLeak player, ElixirLeak top, int topPlayers) {
        return new ElixirLeakView(player.hasMedian(), player.battles(), player.winMedian(), player.loseMedian(),
                top == null ? null : top.battles(), top == null ? null : top.winMedian(),
                top == null ? null : top.loseMedian(), topPlayers);
    }

    /** そのカード入りのデッキが得意なカードも苦手なカードも無ければ空(カード詳細画面に欄ごと出さない)。 */
    public Optional<CardMatchupsView> toCardMatchups(CardMatchups matchups, int cardId, int players,
            Map<Integer, CardsResponse.Card> cardsById, Locale locale) {
        Optional<CardMatchups.Stats> stats = matchups.decksWith(cardId);
        if (stats.isEmpty()) {
            return Optional.empty();
        }
        List<CardMatchupsView.OpponentView> favorable = toOpponents(stats.get().favorable(), cardsById, locale);
        List<CardMatchupsView.OpponentView> unfavorable = toOpponents(stats.get().unfavorable(), cardsById, locale);
        if (favorable.isEmpty() && unfavorable.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new CardMatchupsView(stats.get().battles(), stats.get().winRatePercent(), players,
                CardMatchups.MIN_BATTLES, timeFormatter.instant(matchups.from(), locale),
                timeFormatter.instant(matchups.to(), locale), favorable, unfavorable));
    }

    private List<CardMatchupsView.OpponentView> toOpponents(List<CardMatchups.Opponent> opponents,
            Map<Integer, CardsResponse.Card> cardsById, Locale locale) {
        return opponents.stream()
                .filter(opponent -> cardsById.containsKey(opponent.cardId()))
                .map(opponent -> {
                    CardsResponse.Card card = cardsById.get(opponent.cardId());
                    return new CardMatchupsView.OpponentView(card.id(), labels.cardName(card.name(), locale),
                            url(normalIcon(card), CardIcon::thumb), opponent.battles(),
                            opponent.winRatePercent());
                })
                .toList();
    }

    /**
     * 解説の中のカード名と割合に、同じ画面の一覧のカードを入れる。
     *
     * @param usage    初回の集計が終わる前は null
     * @param matchups 数えられるだけの対戦が無ければ null
     */
    public CardGuide toCardGuide(CardGuide guide, CardUsageView usage, CardMatchupsView matchups) {
        List<CardGuide.Partner> partners = usage == null ? List.of() : usage.partners().stream()
                .map(partner -> new CardGuide.Partner(partner.name(), partner.percent()))
                .toList();
        List<String> weakCards = matchups == null ? List.of() : matchups.unfavorable().stream()
                .map(CardMatchupsView.OpponentView::name)
                .toList();
        return guide.fill(partners, weakCards);
    }

    public List<ClanMemberView> toMembers(List<ClanResponse.Member> members, Map<String, Integer> worldRanks,
            Locale locale) {
        // 一覧内で基準時刻がずれないよう、1回だけ現在時刻を取る。
        Instant now = Instant.now();
        return members.stream()
                .map(member -> {
                    OptionalLong days = MemberActivity.inactiveDays(member.lastSeen(), now);
                    return new ClanMemberView(member.clanRank() > 0 ? member.clanRank() : null,
                            Tags.toPathSegment(member.tag()), GameText.stripFormatting(member.name()),
                            labels.role(member.role(), locale), member.trophies(), member.donations(),
                            days.isPresent() ? days.getAsLong() : null, MemberActivity.isLongInactive(days),
                            timeFormatter.apiTimestamp(member.lastSeen(), locale).iso(), worldRanks.get(member.tag()));
                })
                .toList();
    }

    public ClanMatesView toClanMates(ClanMates mates) {
        return new ClanMatesView(mates.rank(), mates.total(), mates.nearest().stream()
                .map(member -> new ClanMatesView.Mate(member.clanRank(), Tags.toPathSegment(member.tag()),
                        GameText.stripFormatting(member.name())))
                .toList());
    }

    public ClanJoinView toClanJoin(ClanResponse clan, Locale locale) {
        Optional<ClanType> type = ClanType.from(clan.type());
        return new ClanJoinView(type.map(t -> labels.message(t.messageKey(), locale)).orElse(null),
                clan.requiredTrophies(), locationName(clan.location(), locale), clan.donationsPerWeek(),
                type.map(t -> t.openSlots(clan.members())).orElse(0));
    }

    /**
     * 今週1回も攻撃していない人は表に入れず、名前だけを別に並べる。ほぼ全員が0回の週に「0 / 4」の行が
     * 50人分並び、画面が約5,600pxになっていたため。
     */
    public ClanWarView toClanWar(ClanWarParticipation war) {
        Map<Boolean, List<ClanWarView.MemberView>> byAttackedThisWeek = war.members().stream()
                .map(m -> new ClanWarView.MemberView(Tags.toPathSegment(m.tag()),
                        GameText.stripFormatting(m.name()), m.decksUsedToday(), m.decksUsedThisWeek(),
                        m.decksUsedToday() == 0))
                .collect(Collectors.partitioningBy(m -> m.decksUsedThisWeek() > 0));
        return new ClanWarView(
                war.battleDay(),
                war.membersBattledToday(),
                war.members().size(),
                war.decksUsedToday(),
                war.maxDecksToday(),
                ClanWarParticipation.DECKS_PER_DAY,
                byAttackedThisWeek.get(true),
                byAttackedThisWeek.get(false));
    }

    public LastWarView toLastWar(LastWarParticipation war, Locale locale) {
        Map<Boolean, List<LastWarView.MemberView>> byAttacked = war.members().stream()
                .map(m -> new LastWarView.MemberView(Tags.toPathSegment(m.tag()), GameText.stripFormatting(m.name()),
                        m.decksUsed()))
                .collect(Collectors.partitioningBy(m -> m.decksUsed() > 0));
        return new LastWarView(labels.message("clanWar.last.intro", locale, IcuDates.day(war.endedOn())),
                war.membersBattled(), war.members().size(), war.decksUsed(), war.maxDecks(),
                LastWarParticipation.DECKS_PER_WEEK, byAttacked.get(true), byAttacked.get(false));
    }

    public ClanWarHistoryView toClanWarHistory(ClanWarHistory history, Locale locale) {
        NumberFormat numbers = NumberFormat.getIntegerInstance(locale);
        List<ClanWarHistoryView.WeekView> weeks = history.weeks().stream()
                .map(week -> new ClanWarHistoryView.WeekView(
                        labels.message("clanWarLog.endedOn", locale, IcuDates.day(week.endedOn())),
                        week.rank(), week.medals(), signed(week.trophyChange(), numbers),
                        Trend.of(week.trophyChange()).cssClass(),
                        week.isFirstPlace()))
                .toList();
        return new ClanWarHistoryView(weeks, history.firstPlaces(), history.firstPlaceStreak());
    }

    public List<ClanRankingRowView> toClanRankingRows(List<ClanRankingResponse.RankedClan> clans,
            Map<String, Integer> warTrophiesByTag, Locale locale) {
        return clans.stream()
                .map(clan -> new ClanRankingRowView(clan.rank(), Tags.toPathSegment(clan.tag()), clan.tag(),
                        GameText.stripFormatting(clan.name()), clan.clanScore(), clan.members(),
                        locationName(clan.location(), locale), warTrophiesByTag.get(clan.tag())))
                .toList();
    }

    private String locationName(ClanRankingResponse.Location location, Locale locale) {
        return location == null ? null : countryNames.locationName(location.countryCode(), location.name(), locale);
    }

    public PlayerRankingView toPlayerRanking(PlayerRanking ranking, Locale locale) {
        return toPlayerRanking(ranking, null, locale);
    }

    /**
     * dayAgo は約24時間前の世界ランキングの記録。渡したときだけ、今シーズンの順位なら24時間の変化の列を付ける
     * (終わったシーズンの最終順位を代わりに出しているときは、比べる意味が無いので付けない)。
     */
    public PlayerRankingView toPlayerRanking(PlayerRanking ranking, RankingSnapshot dayAgo, Locale locale) {
        String notice = switch (ranking.status()) {
            case CURRENT_SEASON -> null;
            case NEW_SEASON -> labels.message("playerRanking.newSeason", locale, ranking.players().size());
            case FINISHED_SEASON -> labels.message("playerRanking.finishedSeason", locale,
                    IcuDates.month(ranking.finishedSeason()));
            case EMPTY -> labels.message("playerRanking.empty", locale);
            case UNAVAILABLE -> labels.message("ranking.unavailable", locale);
        };
        boolean showChange = dayAgo != null && ranking.isCurrentSeason();
        Map<String, RankingSnapshot.Entry> previous = showChange ? dayAgo.byTag() : Map.of();
        return new PlayerRankingView(ranking.players().stream()
                .map(player -> toPlayerRankingRow(player, showChange
                        ? toRankChange(RankChange.of(player.rank(), rankOf(previous.get(player.tag()))), locale)
                        : null))
                .toList(), notice, showChange);
    }

    private static Integer rankOf(RankingSnapshot.Entry entry) {
        return entry == null ? null : entry.rank();
    }

    private RankChangeView toRankChange(RankChange change, Locale locale) {
        NumberFormat numbers = NumberFormat.getIntegerInstance(locale);
        return switch (change.kind()) {
            case UP -> new RankChangeView("▲" + numbers.format(change.places()),
                    labels.message("playerRanking.change.up", locale, change.places()), Trend.UP.cssClass());
            case DOWN -> new RankChangeView("▼" + numbers.format(change.places()),
                    labels.message("playerRanking.change.down", locale, change.places()), Trend.DOWN.cssClass());
            case SAME -> new RankChangeView("－", labels.message("playerRanking.change.same", locale),
                    Trend.SAME.cssClass());
            case NEW -> new RankChangeView("NEW",
                    labels.message("playerRanking.change.new", locale), Trend.NEW.cssClass());
        };
    }

    private static PlayerRankingRowView toPlayerRankingRow(PlayerRankingResponse.RankedPlayer player,
            RankChangeView change) {
        return new PlayerRankingRowView(player.rank(), Tags.toPathSegment(player.tag()), player.tag(),
                GameText.stripFormatting(player.name()), player.eloRating(),
                player.clan() == null ? null : GameText.stripFormatting(player.clan().name()),
                player.clan() == null ? null : Tags.toPathSegment(player.clan().tag()), change);
    }

    /** missing は公式APIに見つからない人のタグ(PlayerService#missingAmong)。その人の名前にはリンクを付けない。 */
    public RankingReportView toRankingReport(RankingHistoryService.Report report, Set<String> missing, Locale locale) {
        RankingMovements movements = report.movements();
        RankingSnapshot before = movements.before();
        NumberFormat numbers = NumberFormat.getIntegerInstance(locale);
        return new RankingReportView(
                timeFormatter.instant(movements.after().takenAt(), locale),
                before == null ? null : timeFormatter.instant(before.takenAt(), locale),
                movements.top().stream().map(entry -> toTopRow(entry, before != null, missing, numbers, locale))
                        .toList(),
                report.leaderChanges().stream()
                        .map(change -> new RankingReportView.LeaderChangeRow(
                                timeFormatter.instant(change.at(), locale), toLink(change.leader(), missing),
                                toLink(change.previous(), missing)))
                        .toList(),
                movements.climbers().stream()
                        .map(climber -> new RankingReportView.ClimberRow(toLink(climber.entry(), missing),
                                climber.previousRank(), climber.entry().rank(),
                                signed(climber.ratingGain(), numbers)))
                        .toList(),
                movements.dropouts().stream()
                        .map(dropout -> new RankingReportView.DropoutRow(toLink(dropout.previous(), missing),
                                dropout.previous().rank(),
                                dropout.current() == null ? null : dropout.current().rank()))
                        .toList());
    }

    public List<SeasonLinkView> toSeasonLinks(List<YearMonth> seasons, Locale locale) {
        return seasons.stream().map(season -> toSeasonLink(season, locale)).toList();
    }

    public SeasonLinkView toSeasonLink(YearMonth season, Locale locale) {
        return new SeasonLinkView(season.toString(), seasonName(season, locale));
    }

    private String seasonName(YearMonth season, Locale locale) {
        return labels.message("season.name", locale, IcuDates.month(season), SeasonCalendar.number(season));
    }

    /** 今のシーズンの残り時間(「シーズン90の終わりまで あと5日21時間」)。ランキングの画面では、日程の画面へのリンクにする。 */
    public String seasonEndsIn(Instant now, Locale locale) {
        YearMonth season = SeasonCalendar.currentSeason(now);
        return labels.message("seasonSchedule.endsIn", locale, SeasonCalendar.number(season),
                timeFormatter.remaining(Duration.between(now, SeasonCalendar.seasonEnd(season)), locale));
    }

    /** @param upcoming 今のシーズンの後に並べるシーズンの数 */
    public SeasonScheduleView toSeasonSchedule(Instant now, int upcoming, Locale locale) {
        YearMonth current = SeasonCalendar.currentSeason(now);
        int number = SeasonCalendar.number(current);
        Instant end = SeasonCalendar.seasonEnd(current);
        String endText = timeFormatter.zoned(end, locale);
        List<SeasonScheduleView.Row> seasons = Stream.iterate(current, season -> season.plusMonths(1))
                .limit(upcoming + 1)
                .map(season -> new SeasonScheduleView.Row(seasonName(season, locale),
                        timeFormatter.zonedDay(SeasonCalendar.seasonStart(season), locale),
                        timeFormatter.zonedDay(SeasonCalendar.seasonEnd(season), locale),
                        season.equals(current)))
                .toList();
        return new SeasonScheduleView(number, endText, end.toString(), timeFormatter.zoneOffsetMinutes(end, locale),
                labels.message("seasonSchedule.lead", locale, number, IcuDates.month(current), endText, number + 1),
                seasonEndsIn(now, locale),
                // 「Master I」の途中で折り返すと、次の行の頭の I が別の語(英語の「私」)に見える。
                labels.message("ranked.league.1", locale).replace(' ', '\u00A0'), seasons);
    }

    public TrophyDistributionView toTrophyDistribution(PlayerCensus census, String lead, Locale locale) {
        List<TrophyDistributionView.Row> rows = IntStream
                .iterate(TrophyHistogram.MAX_TROPHIES, trophies -> trophies > 0, trophies -> trophies - TROPHY_ROW_STEP)
                .mapToObj(trophies -> new TrophyDistributionView.Row(
                        labels.message("trophies.orMore", locale, trophies),
                        labels.message("player.trophies.top", locale, census.topPercent(trophies)),
                        census.topPercent(trophies),
                        labels.message("player.trophies.top", locale, census.topPercentOfMembers(trophies))))
                .toList();
        return new TrophyDistributionView(lead, rows, List.of(
                censusSample(census, locale), censusPeriod(census, locale),
                labels.message("trophies.method.clansOnly", locale),
                labels.message("trophies.method.cap", locale, TrophyHistogram.MAX_TROPHIES)));
    }

    /** @param weeks 週ごとの標本。新しい順 */
    public PlayerCountView toPlayerCount(PlayerCensus census, List<PlayerCensus> weeks, String lead, Locale locale) {
        return new PlayerCountView(lead, aboutPlayers(census.activePlayersInDay(), locale),
                aboutPlayers(census.activePlayers(), locale), aboutPlayers(census.activePlayersInMonth(), locale),
                weeks.stream()
                        .map(week -> new PlayerCountView.Week(
                                IcuDates.period(week.from(), week.to(), "MMMd", locale),
                                labels.message("playerCount.share", locale, week.activeShare()),
                                labels.message("playerCount.estimate", locale, week.activePlayers())))
                        .toList(),
                List.of(censusSample(census, locale), censusPeriod(census, locale)));
    }

    private String aboutPlayers(long players, Locale locale) {
        return labels.message("playerCount.about", locale, players);
    }

    private String censusSample(PlayerCensus census, Locale locale) {
        return labels.message("census.method.sample", locale, census.knownClans());
    }

    private String censusPeriod(PlayerCensus census, Locale locale) {
        return labels.message("census.method.period", locale,
                IcuDates.period(census.from(), census.to(), "yMMMd", locale), census.clans(), census.members().total());
    }

    /** 終わったシーズンの最終順位の表。断り書きも24時間の変化も無い。 */
    public PlayerRankingView toFinalStandings(List<PlayerRankingResponse.RankedPlayer> players) {
        return new PlayerRankingView(players.stream().map(player -> toPlayerRankingRow(player, null)).toList(),
                null, false);
    }

    public List<DayLinkView> toDayLinks(List<LocalDate> days, Locale locale) {
        return days.stream()
                .map(day -> new DayLinkView(day, labels.message("movements.archive.day", locale,
                        IcuDates.day(day))))
                .toList();
    }

    private RankingReportView.TopRow toTopRow(RankingMovements.TopEntry entry, boolean compared, Set<String> missing,
            NumberFormat numbers, Locale locale) {
        RankingSnapshot.Entry now = entry.entry();
        String change = null;
        String changeClass = null;
        if (compared && entry.previousRank() == null) {
            change = labels.message("movements.change.new", locale);
            changeClass = Trend.NEW.cssClass();
        } else if (compared) {
            int moved = entry.previousRank() - now.rank();
            change = moved > 0 ? "↑" + numbers.format(moved) : moved < 0 ? "↓" + numbers.format(-moved) : "–";
            changeClass = Trend.of(moved).cssClass();
        }
        Integer ratingChange = entry.ratingChange();
        return new RankingReportView.TopRow(now.rank(), toLink(now, missing), now.rating(), change, changeClass,
                ratingChange == null ? null : signed(ratingChange, numbers),
                ratingChange == null ? null : Trend.of(ratingChange).cssClass());
    }

    private static PlayerLinkView toLink(RankingSnapshot.Entry entry, Set<String> missing) {
        return new PlayerLinkView(entry.name(),
                missing.contains(entry.tag()) ? null : Tags.toPathSegment(entry.tag()));
    }

    private static String signed(int value, NumberFormat numbers) {
        return value > 0 ? "+" + numbers.format(value) : value == 0 ? "±0" : numbers.format(value);
    }

    public List<ProPlayerView> toProPlayers(List<ProPlayerService.Entry> entries, Locale locale) {
        return entries.stream().map(entry -> toProPlayer(entry, locale)).toList();
    }

    private ProPlayerView toProPlayer(ProPlayerService.Entry entry, Locale locale) {
        ProPlayer pro = entry.pro();
        String channelUrl = pro.channel() == null ? null : pro.channel().toString();
        ProBadgeView badge = toProBadge(pro, locale);
        if (!entry.available()) {
            return new ProPlayerView(badge, Tags.toPathSegment(pro.tag()), false, null, null, null, null, null,
                    channelUrl, pro.channelService());
        }
        PlayerResponse player = entry.player();
        String inGameName = GameText.stripFormatting(player.name());
        return new ProPlayerView(badge, Tags.toPathSegment(pro.tag()), true,
                inGameName.equalsIgnoreCase(pro.name()) ? null : inGameName,
                entry.rank(), player.currentRankedRating(), player.trophies(),
                entry.deck() == null ? null : toCurrentDeck(entry.deck(), locale), channelUrl, pro.channelService());
    }

    public ProBadgeView toProBadge(ProPlayer pro, Locale locale) {
        return new ProBadgeView(pro.name(), pro.kind().code(), labels.message("pros.kind." + pro.kind().code(), locale),
                pro.team(), countryNames.countryName(pro.country(), pro.country(), locale));
    }

    public List<FavoritePlayerView> toFavoritePlayerRows(List<FavoriteFetch<PlayerResponse>> results, Locale locale) {
        return results.stream().map(result -> toFavoritePlayerRow(result, locale)).toList();
    }

    private FavoritePlayerView toFavoritePlayerRow(FavoriteFetch<PlayerResponse> result, Locale locale) {
        String pathTag = result.tag();
        String tag = Tags.normalize(pathTag);
        if (result instanceof FavoriteFetch.Found<PlayerResponse> found) {
            PlayerResponse player = found.value();
            return new FavoritePlayerView(FavoriteRowStatus.FOUND, pathTag, tag,
                    GameText.stripFormatting(player.name()), player.trophies(), toCurrentRanked(player, locale),
                    player.clan() == null ? null : GameText.stripFormatting(player.clan().name()),
                    player.clan() == null ? null : Tags.toPathSegment(player.clan().tag()));
        }
        return new FavoritePlayerView(statusOf(result), pathTag, tag, result.name(), null, null, null, null);
    }

    public List<FavoriteClanView> toFavoriteClanRows(List<FavoriteFetch<ClanResponse>> results) {
        return results.stream().map(this::toFavoriteClanRow).toList();
    }

    private FavoriteClanView toFavoriteClanRow(FavoriteFetch<ClanResponse> result) {
        String pathTag = result.tag();
        String tag = Tags.normalize(pathTag);
        if (result instanceof FavoriteFetch.Found<ClanResponse> found) {
            ClanResponse clan = found.value();
            return new FavoriteClanView(FavoriteRowStatus.FOUND, pathTag, tag,
                    GameText.stripFormatting(clan.name()), clan.clanScore(), clan.members());
        }
        return new FavoriteClanView(statusOf(result), pathTag, tag, result.name(), null, null);
    }

    // sealedなので、取得の結果の種類を足すとここがコンパイルで止まる。
    private static FavoriteRowStatus statusOf(FavoriteFetch<?> result) {
        return switch (result) {
            case FavoriteFetch.Found<?> found -> FavoriteRowStatus.FOUND;
            case FavoriteFetch.NotFound<?> notFound -> FavoriteRowStatus.NOT_FOUND;
            case FavoriteFetch.Unavailable<?> unavailable -> FavoriteRowStatus.UNAVAILABLE;
        };
    }

    public List<CountryOptionView> toCountryOptions(List<Country> countries, Locale locale) {
        return countries.stream()
                .map(country -> new CountryOptionView(country.countryCode(), countryName(country, locale)))
                .sorted(countryNames.byDisplayOrder(CountryOptionView::code, CountryOptionView::name, locale))
                .toList();
    }

    public String countryName(Country country, Locale locale) {
        return countryNames.countryName(country.countryCode(), country.englishName(), locale);
    }

    /** details は候補のタグをキーにした今のプロフィール(取っていない人は入っていない)。 */
    public List<PlayerNameMatchView> toPlayerNameMatches(List<PlayerNameMatch> players,
            Map<String, PlayerResponse> details, Locale locale) {
        return players.stream()
                .map(player -> new PlayerNameMatchView(GameText.stripFormatting(player.name()), player.tag(),
                        Tags.toPathSegment(player.tag()),
                        player.lastSeen() == null ? null : timeFormatter.instant(player.lastSeen(), locale),
                        Optional.ofNullable(details.get(player.tag())).map(this::toProfile).orElse(null), null))
                .toList();
    }

    /** 名前検索の一番上に出すプロ・クリエイター。名前は、検索語に当たった活動名で出す(ゲーム内の名前は違うことがある)。 */
    public List<PlayerNameMatchView> toProMatches(List<ProPlayer> pros, Locale locale) {
        return pros.stream()
                .map(pro -> new PlayerNameMatchView(pro.name(), pro.tag(), Tags.toPathSegment(pro.tag()), null, null,
                        toProBadge(pro, locale)))
                .toList();
    }

    private PlayerProfileView toProfile(PlayerResponse player) {
        return new PlayerProfileView(player.trophies(), kingTowerLevel(player),
                player.clan() == null ? null : GameText.stripFormatting(player.clan().name()), player.currentRank());
    }

    public List<ClanSummaryView> toClanSummaries(List<ClanSearchResponse.ClanSummary> clans) {
        return clans.stream()
                .map(clan -> new ClanSummaryView(Tags.toPathSegment(clan.tag()), clan.tag(),
                        GameText.stripFormatting(clan.name()), clan.clanScore(), clan.members()))
                .toList();
    }

    private BattleSummaryView toBattleSummary(BattleLogEntry battle, String viewerTag,
            Map<String, WorldRankMark> worldRanks, Locale locale) {
        BattleResult.Score score = BattleResult.scoreOf(battle);
        return new BattleSummaryView(
                battle.battleTime(),
                timeFormatter.apiTimestamp(battle.battleTime(), locale),
                gameModeOf(battle, locale),
                BattleResult.of(battle),
                score.team(),
                score.opponent(),
                score.rounds(),
                toBattleOpponents(battle.opponent(), worldRanks, locale),
                toLinks(battle.team().stream().filter(p -> !isViewer(p, viewerTag)).toList()),
                battle.team().stream().filter(p -> isViewer(p, viewerTag)).findFirst()
                        .map(viewer -> toTrophyChange(battle, viewer, locale)).orElse(null),
                battle.team().stream().filter(p -> isViewer(p, viewerTag)).findFirst()
                        .map(viewer -> toCards(viewer.cards(), false, locale)).orElse(List.of()));
    }

    private TrophyChangeView toTrophyChange(BattleLogEntry battle, BattleLogEntry.Participant participant, Locale locale) {
        return TrophyChange.of(battle.type(), participant.trophyChange(), battle.leagueNumber())
                .map(change -> new TrophyChangeView(
                        labels.message(change.kind() == TrophyChange.Kind.TROPHIES
                                ? "battlelog.change.trophies" : "battlelog.change.rating", locale),
                        (change.gained() ? "+" : "") + NumberFormat.getIntegerInstance(locale).format(change.amount()),
                        change.gained()))
                .orElse(null);
    }

    private static List<PlayerLinkView> toLinks(List<BattleLogEntry.Participant> participants) {
        return participants.stream()
                .map(p -> new PlayerLinkView(GameText.stripFormatting(p.name()), Tags.toPathSegment(p.tag())))
                .toList();
    }

    /** 2v2はカードレベルがほぼ揃えられていて比べる意味が薄いため、平均レベルを出さない。 */
    private List<OpponentView> toBattleOpponents(List<BattleLogEntry.Participant> participants,
            Map<String, WorldRankMark> worldRanks, Locale locale) {
        boolean teamBattle = participants.size() > 1;
        return participants.stream()
                .map(p -> new OpponentView(GameText.stripFormatting(p.name()), Tags.toPathSegment(p.tag()),
                        teamBattle ? null : averageLevelOf(p),
                        toCards(p.cards(), false, locale),
                        toWorldRankMark(p.tag(), worldRanks, locale)))
                .toList();
    }

    /** 世界ランキングに載ったことのあるプレイヤーが公式APIに見つからないときに、エラー画面に出す文。 */
    public String toMissingPlayerMessage(WorldRankMark mark, Locale locale) {
        return mark.currentSeason()
                ? labels.message("error.playerNotFound.ranked", locale, mark.rank())
                : labels.message("error.playerNotFound.formerlyRanked", locale, mark.rank(),
                        IcuDates.month(mark.finalSeason()));
    }

    /** 対戦相手の名前の横の印。今シーズンは最高順位、過去はそのシーズンの最終順位(説明にシーズンを出す)。 */
    private WorldRankMarkView toWorldRankMark(String tag, Map<String, WorldRankMark> worldRanks, Locale locale) {
        WorldRankMark mark = tag == null ? null : worldRanks.get(Tags.normalize(tag));
        if (mark == null) {
            return null;
        }
        return mark.currentSeason()
                ? new WorldRankMarkView(labels.message("worldRankMark.current", locale, mark.rank()),
                        labels.message("worldRankMark.current.title", locale))
                : new WorldRankMarkView(labels.message("worldRankMark.past", locale, mark.rank()),
                        labels.message("worldRankMark.past.title", locale, IcuDates.month(mark.finalSeason())));
    }

    /** デュエルは全ラウンドのデッキ(8枚ずつ)を合わせた平均。どれかのラウンドのデッキがそろっていなければ null。 */
    private static Double averageLevelOf(BattleLogEntry.Participant participant) {
        if (participant.rounds() == null || participant.rounds().isEmpty()) {
            return toNullable(Deck.averageLevel(inGameLevels(participant.cards())));
        }
        List<OptionalDouble> byRound = participant.rounds().stream()
                .map(round -> Deck.averageLevel(inGameLevels(round.cards())))
                .toList();
        if (byRound.stream().anyMatch(OptionalDouble::isEmpty)) {
            return null;
        }
        return byRound.stream().mapToDouble(OptionalDouble::getAsDouble).average().orElseThrow();
    }

    /** 公式APIのteamは、見ているプレイヤーが先頭とは限らない(2v2で味方が先に来ることがある)。 */
    static List<BattleLogEntry.Participant> viewerFirst(List<BattleLogEntry.Participant> team, String viewerTag) {
        return team.stream()
                .sorted(Comparator.comparing(p -> !isViewer(p, viewerTag)))
                .toList();
    }

    private static boolean isViewer(BattleLogEntry.Participant participant, String viewerTag) {
        return viewerTag != null && participant.tag() != null
                && Tags.normalize(participant.tag()).equals(Tags.normalize(viewerTag));
    }

    /**
     * @param score          この側のスコア(クラウン数。デュエルでは取ったラウンドの数)
     * @param opponentRounds デュエルなら反対側の1人のラウンド、ほかの対戦では null
     */
    private List<ParticipantView> toParticipants(List<BattleLogEntry.Participant> side, BattleResult result,
            int score, boolean roundScore, List<BattleLogEntry.Round> opponentRounds, BattleLogEntry battle,
            String viewerTag, Map<String, WorldRankMark> worldRanks, Locale locale) {
        return side.stream()
                .map(participant -> new ParticipantView(
                        participant.tag(),
                        Tags.toPathSegment(participant.tag()),
                        GameText.stripFormatting(participant.name()),
                        score,
                        roundScore,
                        result,
                        toCards(participant.cards(), false, locale),
                        toCards(participant.supportCards(), true, locale),
                        toDeckMeta(participant.cards(), participant.supportCards()),
                        isViewer(participant, viewerTag),
                        toTrophyChange(battle, participant, locale),
                        // デュエルの elixirLeaked は最後のラウンドの値なので、ラウンドごとに出す。
                        BOAT_BATTLE_TYPE.equals(battle.type()) || opponentRounds != null ? null
                                : participant.elixirLeaked(),
                        opponentRounds == null ? List.of() : toRounds(participant, opponentRounds, locale),
                        toWorldRankMark(participant.tag(), worldRanks, locale)))
                .toList();
    }

    private List<RoundView> toRounds(BattleLogEntry.Participant participant,
            List<BattleLogEntry.Round> opponentRounds, Locale locale) {
        List<BattleLogEntry.Round> rounds = participant.rounds();
        List<RoundView> views = new ArrayList<>();
        for (int i = 0; i < rounds.size(); i++) {
            BattleLogEntry.Round round = rounds.get(i);
            int opponentCrowns = i < opponentRounds.size() ? opponentRounds.get(i).crowns() : 0;
            views.add(new RoundView(i + 1, round.crowns(), opponentCrowns,
                    BattleResult.of(round.crowns(), opponentCrowns), toCards(round.cards(), false, locale),
                    toDeckMeta(round.cards(), participant.supportCards()), round.elixirLeaked()));
        }
        return views;
    }

    static DeckMetaView toDeckMeta(List<BattleLogEntry.Card> deck, List<BattleLogEntry.Card> supportCards) {
        List<BattleLogEntry.Card> cards = deck == null ? List.of() : deck;
        List<Integer> elixirCosts = cards.stream().map(BattleLogEntry.Card::elixirCost).toList();
        List<Integer> cardIds = cards.stream().map(BattleLogEntry.Card::id).toList();
        Integer towerTroopId = supportCards == null || supportCards.isEmpty() ? null : supportCards.get(0).id();
        return deckMeta(cardIds, towerTroopId, elixirCosts, toNullable(Deck.averageLevel(inGameLevels(cards))));
    }

    private static List<Integer> inGameLevels(List<BattleLogEntry.Card> cards) {
        if (cards == null) {
            return List.of();
        }
        return cards.stream().map(card -> CardLevel.inGame(card.level(), card.maxLevel())).toList();
    }

    /** 通常の形の画像。カードが分からない・公式APIが画像を返さず代わりの画像も無いときは null。 */
    private CardIcon normalIcon(CardsResponse.Card card) {
        return card == null ? null
                : cardImages.normalIcon(card.name(), card.iconUrls() == null ? null : card.iconUrls().medium());
    }

    private static Double toNullable(OptionalDouble value) {
        return value.isPresent() ? value.getAsDouble() : null;
    }

    /** tower はタワーユニットの並びか(エリクサーを払わず、進化・ヒーローも無い)。 */
    private List<CardView> toCards(List<BattleLogEntry.Card> cards, boolean tower, Locale locale) {
        if (cards == null) {
            return List.of();
        }
        return cards.stream()
                .map(card -> {
                    CardForm form = tower ? CardForm.NORMAL : CardForm.ofBattle(card.evolutionLevel());
                    BattleLogEntry.IconUrls icons = card.iconUrls();
                    CardIcon icon = icons == null ? null
                            : iconFor(card.name(), form, icons.medium(), icons.evolutionMedium(), icons.heroMedium());
                    return new CardView(card.id(), labels.cardName(card.name(), locale), url(icon, CardIcon::thumb),
                            url(icon, CardIcon::mini), CardLevel.inGame(card.level(), card.maxLevel()), form,
                            formLabel(form, locale), toElixirBadge(card.elixirCost(), tower, locale));
                })
                .toList();
    }

    /** matchups が null なら、カード詳細画面の「苦手なカード」へはつながない。 */
    private List<CardPerformanceView> toPerformances(List<PlayerBattleStats.CardPerformance> performances,
            CardMatchups matchups, Locale locale) {
        return performances.stream()
                .map(card -> new CardPerformanceView(card.cardId(), labels.cardName(card.cardName(), locale),
                        url(cardImages.normalIcon(card.cardName(), card.iconUrl()), CardIcon::thumb), card.uses(),
                        card.wins(),
                        card.winRatePercent(),
                        matchups != null && matchups.decksWith(card.cardId())
                                .filter(stats -> !stats.unfavorable().isEmpty()).isPresent()))
                .toList();
    }

    private String gameModeOf(BattleLogEntry battle, Locale locale) {
        // 戦績サマリーと連勝の集計から外している対戦なので、一覧でも見分けられるようにする。
        if (BattleExclusion.of(battle).orElse(null) == BattleExclusion.BOAT_DEFENSE) {
            return labels.message("battletype.boatDefense", locale);
        }
        String mode = labels.gameMode(battle.type(), battle.gameMode() != null ? battle.gameMode().name() : null, locale);
        if (battle.isRanked()) {
            OptionalInt league = RankedLeague.of(battle.leagueNumber());
            if (league.isPresent()) {
                return labels.message("battlelog.modeWithLeague", locale, mode, leagueName(league.getAsInt(), locale));
            }
        }
        return mode;
    }

    private String leagueName(int league, Locale locale) {
        return labels.message("ranked.league." + league, locale);
    }

    /** 今シーズンのランク戦の成績。世界の順位のある人は順位、無い人はリーグ。どちらも出せない人(ランク戦に入れない人など)は null。 */
    public RankedStandingView toCurrentRanked(PlayerResponse player, Locale locale) {
        return RankedStanding.of(player, Instant.now())
                .map(ranked -> new RankedStandingView(rankedStandingLabel(ranked, locale), ranked.rating()))
                .orElse(null);
    }

    private String rankedStandingLabel(RankedStanding ranked, Locale locale) {
        return ranked.rank() != null ? labels.message("player.ranked.rank", locale, ranked.rank())
                : leagueName(ranked.league(), locale);
    }

    public PlayerComparisonView toPlayerComparison(PlayerComparison comparison, Locale locale) {
        NumberFormat numbers = NumberFormat.getIntegerInstance(locale);
        List<PlayerComparisonView.RowView> standings = new ArrayList<>();
        standings.add(comparisonRow("player.trophies", comparison, comparison.trophies(),
                side -> numbers.format(side.player().trophies()), side -> List.of(), locale));
        // ランク戦の行は、2人とも成績が無ければ「—」が並ぶだけなので出さない。
        if (comparison.left().ranked() != null || comparison.right().ranked() != null) {
            standings.add(comparisonRow("player.ranked.current", comparison, comparison.ranked(),
                    side -> side.ranked() == null ? null : rankedStandingLabel(side.ranked(), locale),
                    side -> ratingNotes(side.ranked() == null ? null : side.ranked().rating(), locale), locale));
        }
        List<PlayerComparisonView.RowView> records = new ArrayList<>();
        records.add(comparisonRow("compare.recent", comparison, comparison.recentWinRate(),
                side -> side.recent() == null ? null : scoreLabel(side.recent().wins(), side.recent().losses(), locale),
                side -> recentNotes(side.recent(), locale), locale));
        records.add(comparisonRow("compare.lifetimeWinRate", comparison, comparison.lifetimeWinRate(),
                side -> side.lifetimeWinRate().isEmpty() ? null
                        : percentFormat(1, locale).format(side.lifetimeWinRate().getAsDouble() / 100),
                side -> side.lifetimeWinRate().isEmpty() ? List.of()
                        : List.of(scoreLabel(side.player().wins(), side.player().losses(), locale)), locale));
        records.add(comparisonRow("player.threeCrownWins", comparison, comparison.threeCrownWins(),
                side -> numbers.format(side.player().threeCrownWins()), side -> List.of(), locale));
        if (comparison.left().bestRank() != null || comparison.right().bestRank() != null) {
            records.add(comparisonRow("player.ranked.best", comparison, comparison.bestRank(),
                    side -> side.bestRank() == null ? null
                            : labels.message("player.ranked.rank", locale, side.bestRank()),
                    side -> ratingNotes(side.bestRank() == null ? null
                            : side.player().bestPathOfLegendSeasonResult().trophies(), locale), locale));
        }
        return new PlayerComparisonView(
                List.of(toComparedPlayer(comparison.left()), toComparedPlayer(comparison.right())), standings, records);
    }

    private PlayerComparisonView.PlayerView toComparedPlayer(PlayerComparison.Side side) {
        PlayerResponse player = side.player();
        return new PlayerComparisonView.PlayerView(Tags.toPathSegment(player.tag()), player.tag(),
                GameText.stripFormatting(player.name()),
                side.recent() == null ? DailyRecordView.UNAVAILABLE : toDailyRecord(side.daily()));
    }

    /** @param value その人には無い値なら null を返す */
    private PlayerComparisonView.RowView comparisonRow(String labelKey, PlayerComparison comparison,
            PlayerComparison.Better better, Function<PlayerComparison.Side, String> value,
            Function<PlayerComparison.Side, List<String>> notes, Locale locale) {
        return new PlayerComparisonView.RowView(labels.message(labelKey, locale), List.of(
                comparisonCell(comparison.left(), value, notes, better == PlayerComparison.Better.LEFT),
                comparisonCell(comparison.right(), value, notes, better == PlayerComparison.Better.RIGHT)));
    }

    private static PlayerComparisonView.CellView comparisonCell(PlayerComparison.Side side,
            Function<PlayerComparison.Side, String> value, Function<PlayerComparison.Side, List<String>> notes,
            boolean better) {
        return new PlayerComparisonView.CellView(Objects.requireNonNullElse(value.apply(side), "—"), notes.apply(side),
                better);
    }

    private String scoreLabel(int wins, int losses, Locale locale) {
        return labels.message("player.recent.value", locale, wins, losses);
    }

    private List<String> ratingNotes(Integer rating, Locale locale) {
        return rating == null ? List.of() : List.of(labels.message("player.ranked.rating", locale, rating));
    }

    private List<String> recentNotes(PlayerBattleStats recent, Locale locale) {
        if (recent == null || recent.total() == 0) {
            return List.of();
        }
        String winRate = labels.message("stats.winRate", locale, recent.winRatePercent());
        return recent.draws() == 0 ? List.of(winRate)
                : List.of(winRate, labels.message("stats.draws", locale, recent.draws()));
    }
}
