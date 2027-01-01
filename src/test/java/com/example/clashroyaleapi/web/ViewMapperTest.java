package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.dto.ClanRankingResponse;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.PlayerRankingResponse;
import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.config.IcuMessageSource;
import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.BalanceUsage;
import com.example.clashroyaleapi.domain.BalanceWinRates;
import com.example.clashroyaleapi.domain.BattleResult;
import com.example.clashroyaleapi.domain.CardAbility;
import com.example.clashroyaleapi.domain.CardCollection;
import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.CardGuide;
import com.example.clashroyaleapi.domain.CardStats;
import com.example.clashroyaleapi.domain.CardUsage;
import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.ClanWarParticipation;
import com.example.clashroyaleapi.domain.DailyBattles;
import com.example.clashroyaleapi.domain.DailyQuiz;
import com.example.clashroyaleapi.domain.DeckWinRates;
import com.example.clashroyaleapi.domain.FavoriteFetch;
import com.example.clashroyaleapi.domain.LeaderHistory;
import com.example.clashroyaleapi.domain.PlayerBattleStats;
import com.example.clashroyaleapi.domain.PlayerCensus;
import com.example.clashroyaleapi.domain.PlayerComparison;
import com.example.clashroyaleapi.domain.QuizQuestion;
import com.example.clashroyaleapi.domain.RankedLeague;
import com.example.clashroyaleapi.domain.RankedStanding;
import com.example.clashroyaleapi.domain.RankingMovements;
import com.example.clashroyaleapi.domain.RankingSnapshot;
import com.example.clashroyaleapi.domain.SeasonRankLog;
import com.example.clashroyaleapi.domain.SimilarDecks;
import com.example.clashroyaleapi.domain.TopBattle;
import com.example.clashroyaleapi.domain.TopDecks;
import com.example.clashroyaleapi.domain.TrophyChange;
import com.example.clashroyaleapi.domain.TrophyHistogram;
import com.example.clashroyaleapi.domain.WorldRankMark;
import com.example.clashroyaleapi.service.CardIcon;
import com.example.clashroyaleapi.service.CardImageService;
import com.example.clashroyaleapi.service.CardService;
import com.example.clashroyaleapi.service.PlayerRanking;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.store.ClasspathFiles;
import com.example.clashroyaleapi.web.view.PlayerCountView;
import com.example.clashroyaleapi.web.view.RankedStandingView;
import com.example.clashroyaleapi.web.view.BalanceUpdateView;
import com.example.clashroyaleapi.web.view.BattleDetailView;
import com.example.clashroyaleapi.web.view.CardCatalogGroupView;
import com.example.clashroyaleapi.web.view.CardCatalogItemView;
import com.example.clashroyaleapi.web.view.ClanWarView;
import com.example.clashroyaleapi.web.view.CardCollectionView;
import com.example.clashroyaleapi.web.view.CardDetailView;
import com.example.clashroyaleapi.web.view.CardMatchupsView;
import com.example.clashroyaleapi.web.view.CardOptionView;
import com.example.clashroyaleapi.web.view.CardStatsView;
import com.example.clashroyaleapi.web.view.CardUsageView;
import com.example.clashroyaleapi.web.view.CardView;
import com.example.clashroyaleapi.web.view.ClanJoinView;
import com.example.clashroyaleapi.web.view.ClanRankingRowView;
import com.example.clashroyaleapi.web.view.BattleSummaryView;
import com.example.clashroyaleapi.web.view.DailyRecordView;
import com.example.clashroyaleapi.web.view.DeckFilterRowView;
import com.example.clashroyaleapi.web.view.FavoriteClanView;
import com.example.clashroyaleapi.web.view.FavoritePlayerView;
import com.example.clashroyaleapi.web.view.OpponentView;
import com.example.clashroyaleapi.web.view.ParticipantView;
import com.example.clashroyaleapi.web.view.PlayerComparisonView;
import com.example.clashroyaleapi.web.view.PlayerComparisonView.CellView;
import com.example.clashroyaleapi.web.view.PlayerComparisonView.RowView;
import com.example.clashroyaleapi.web.view.PlayerLinkView;
import com.example.clashroyaleapi.web.view.PlayerProgressView;
import com.example.clashroyaleapi.web.view.PlayerRankingView;
import com.example.clashroyaleapi.web.view.RankingReportView;
import com.example.clashroyaleapi.web.view.QuizView;
import com.example.clashroyaleapi.web.view.RankChangeView;
import com.example.clashroyaleapi.web.view.SeasonScheduleView;
import com.example.clashroyaleapi.web.view.TopPlayerDeckView;
import com.example.clashroyaleapi.web.view.TrophyChangeView;
import com.example.clashroyaleapi.web.view.TrophyDistributionView;
import com.example.clashroyaleapi.web.view.WinRateDeckView;
import com.example.clashroyaleapi.web.view.WorldRankMarkView;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 2v2で「自分」と「味方」を取り違えない並べ方を中心に検証する。ラベル解決はモックで素通しにする。 */
class ViewMapperTest {

    private LabelResolver labels;
    private CardImageService cardImages;
    private ViewMapper viewMapper;

    @BeforeEach
    void setUp() {
        labels = mock(LabelResolver.class);
        when(labels.gameMode(anyString(), anyString(), any())).thenAnswer(invocation -> invocation.getArgument(1));
        when(labels.cardName(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(labels.rarity(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        cardImages = mock(CardImageService.class);
        when(cardImages.formIcon(any(), any(), any())).thenAnswer(invocation -> icon(invocation.getArgument(2)));
        when(cardImages.normalIcon(any(), any())).thenAnswer(invocation -> icon(invocation.getArgument(1)));
        viewMapper = new ViewMapper(labels, mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
    }

    private static CardIcon icon(String url) {
        return url == null ? null : new CardIcon(url, url, url);
    }

    @Test
    void シーズンの日程は今のシーズンの終わりと残り時間とその先のシーズンを出す() {
        IcuMessageSource messages = IcuMessageSource.forBasename("messages");
        ViewMapper mapper = new ViewMapper(new LabelResolver(messages), mock(CountryNames.class),
                new TimeFormatter(messages), cardImages);

        SeasonScheduleView schedule = mapper.toSeasonSchedule(Instant.parse("2026-12-29T12:00:00Z"), 2, Locale.JAPANESE);

        assertEquals(90, schedule.number());
        assertEquals("2027-01-04T09:00:00Z", schedule.endIso());
        assertEquals("今のシーズンはシーズン90(2026年12月)です。2027年1月4日(月) 18:00(日本時間)に終わり、"
                + "続けてシーズン91が始まります。", schedule.lead());
        assertEquals("シーズン90の終わりまで あと5日21時間", schedule.endsIn());
        assertEquals("マスターI", schedule.firstLeague());
        assertEquals(List.of(
                new SeasonScheduleView.Row("シーズン90(2026年12月)", "12月7日", "1月4日", true),
                new SeasonScheduleView.Row("シーズン91(2027年1月)", "1月4日", "2月1日", false),
                new SeasonScheduleView.Row("シーズン92(2027年2月)", "2月1日", "3月1日", false)),
                schedule.seasons());
    }

    @Test
    void トロフィーの分布は14000から1000ずつ下げて並べ人口は週ごとに割合と人数を出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        TrophyHistogram members = TrophyHistogram.EMPTY.plus(500).plus(4_500).plus(12_000).plus(14_000);
        TrophyHistogram active = TrophyHistogram.EMPTY.plus(12_000).plus(14_000);
        PlayerCensus census = PlayerCensus.of(List.of(new ClanSample(LocalDate.of(2026, 12, 28), 3_000_000, 1000,
                1, 3, 2, members, active))).orElseThrow();

        TrophyDistributionView distribution = mapper.toTrophyDistribution(census, "導入の文", Locale.JAPANESE);
        PlayerCountView playerCount = mapper.toPlayerCount(census, List.of(census), "導入の文", Locale.JAPANESE);

        assertEquals(14, distribution.rows().size());
        assertEquals(new TrophyDistributionView.Row("14,000以上", "上位50%", 50, "上位25%"),
                distribution.rows().getFirst());
        assertEquals(new TrophyDistributionView.Row("1,000以上", "上位100%", 100, "上位75%"),
                distribution.rows().getLast());
        assertTrue(distribution.method().get(1).contains("1,000クラン・4人を調べたものです(2026年12月28日)"));
        assertEquals("約3000人", playerCount.day());
        assertEquals("約6000人", playerCount.week());
        assertEquals("約9000人", playerCount.month());
        assertEquals(List.of(new PlayerCountView.Week("12月28日", "50.0%", "6000人")), playerCount.weeks());
    }

    @Test
    void カードの画像は見せる大きさに合うものを使う() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        when(cardImages.normalIcon(any(), any())).thenReturn(new CardIcon("large", "thumb", "mini"));
        CardsResponse.Card knight = new CardsResponse.Card(1, "Knight", 16, null, 3, "common",
                new CardsResponse.Card.IconUrls("knight.png", null, null));
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Knight", 16, 16, 3, null,
                        new BattleLogEntry.IconUrls("knight.png", null, null))), List.of(), null)));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 12, 24), 52, List.of(
                new QuizQuestion.Elixir(1, false, List.of(1, 2, 3, 4), 2),
                new QuizQuestion.HpOrder(List.of(new QuizQuestion.HpCard(1, null, 2822))),
                new QuizQuestion.Hits(1, new QuizQuestion.HpCard(1, null, 2822), 202, List.of(12, 13, 14, 15), 2)));

        CardView inDeck = mapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards().get(0);
        List<QuizView.Question> questions = mapper.toQuiz(quiz, Map.of(1, knight), stats(), Locale.JAPANESE).questions();

        assertEquals("thumb", inDeck.iconUrl());
        assertEquals("mini", inDeck.miniIconUrl());
        assertEquals("large", mapper.toCardDetail(knight, stats(), Locale.JAPANESE).iconUrl());
        assertEquals("large", questions.get(0).cards().get(0).iconUrl());
        assertEquals("thumb", questions.get(1).cards().get(0).iconUrl());
        assertEquals(List.of("large", "large"), questions.get(2).cards().stream().map(QuizView.Card::iconUrl).toList());
    }

    @Test
    void カードコレクションは最大レベルの割合を四捨五入して求める() {
        CardCollection collection = CardCollection.of(List.of(
                new PlayerResponse.OwnedCard(1, "Knight", 16, 16, 1, "common"),
                new PlayerResponse.OwnedCard(2, "Skeletons", 10, 16, 1, "common"),
                new PlayerResponse.OwnedCard(3, "Archers", 16, 16, 1, "common")));

        CardCollectionView view = viewMapper.toCardCollection(collection, Locale.JAPANESE);

        assertEquals(3, view.totalCards());
        assertEquals(2, view.maxedCards());
        assertEquals(67, view.maxedPercent());
        assertEquals(1, view.rarities().size());
        assertEquals("common", view.rarities().get(0).rarityLabel());
        assertEquals(67, view.rarities().get(0).maxedPercent());
    }

    @Test
    void 対戦詳細では見ているプレイヤーを先頭にし味方と区別する() {
        // 公式APIのteamは、見ているプレイヤーが先頭とは限らない(実データで味方が先頭の2v2があった)。
        BattleLogEntry duel = duel(List.of(participant("#MATE", "Mate"), participant("#VIEWER", "Viewer")));

        BattleDetailView detail = viewMapper.toBattleDetail(duel, "viewer", Map.of(), Locale.JAPANESE);

        List<ParticipantView> team = detail.team();
        assertEquals("Viewer", team.get(0).name());
        assertTrue(team.get(0).viewer());
        assertEquals("Mate", team.get(1).name());
        assertFalse(team.get(1).viewer());
        assertTrue(detail.opponents().stream().noneMatch(ParticipantView::viewer));
    }

    @Test
    void 対戦履歴では相手を全員出し見ているプレイヤー以外を味方にする() {
        BattleLogEntry duel = duel(List.of(participant("#MATE", "Mate"), participant("#VIEWER", "Viewer")));

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(duel), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        assertEquals(List.of("Opp1", "Opp2"), summary.opponents().stream().map(OpponentView::name).toList());
        assertEquals(List.of("Mate"), summary.teammates().stream().map(PlayerLinkView::name).toList());
    }

    @Test
    void 表示する名前からは色指定タグを取り除く() {
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("Ladder"),
                List.of(participant("#VIEWER", "Viewer")), List.of(participant("#OPP1", "<c6>Ale :D")), null);

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        assertEquals("Ale :D", summary.opponents().get(0).name());
        assertTrue(summary.teammates().isEmpty());
    }

    @Test
    void キングタワーレベルが0なら出さない() {
        PlayerResponse active = new PlayerResponse("#AAA", "a", 13, 0, 0, 0, 0, 0, null, List.of(), List.of(), null, null,
                null, List.of());
        PlayerResponse dormant = new PlayerResponse("#BBB", "b", 0, 0, 0, 0, 0, 0, null, List.of(), List.of(), null, null,
                null, List.of());

        assertEquals(13, viewMapper.kingTowerLevel(active));
        assertNull(viewMapper.kingTowerLevel(dormant));
    }

    @Test
    void 船のバトルの守備側は集計から外していると分かる名前で出す() {
        when(labels.message("battletype.boatDefense", Locale.JAPANESE)).thenReturn("クラン対戦(船の防衛)");
        BattleLogEntry defense = boatBattle("defender");
        BattleLogEntry attack = boatBattle("attacker");

        List<BattleSummaryView> summaries =
                viewMapper.toBattleSummaries(List.of(defense, attack), "#VIEWER", Map.of(), Locale.JAPANESE);

        assertEquals("クラン対戦(船の防衛)", summaries.get(0).gameMode());
        assertEquals("ClanWar_BoatBattle", summaries.get(1).gameMode());
    }

    /** APIのlevelはレアリティごとに数え直した値なので、ゲーム内表記に直してから平均する。 */
    @Test
    void 対戦相手の平均レベルはゲーム内表記で求める() {
        List<BattleLogEntry.Card> deck = List.of(
                card(14, 16), card(14, 16), card(14, 16), card(14, 16),
                card(12, 14), card(12, 14), card(9, 11), card(5, 8));
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("Ladder"), List.of(participant("#VIEWER", "Viewer")),
                List.of(new BattleLogEntry.Participant("#OPP1", "Opp1", 0, deck, List.of(), null)), null);

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        // ゲーム内表記ではコモン14・レア14・エピック14・レジェンダリー13。生値の平均(11.75)にならないこと。
        assertEquals(13.875, summary.opponents().get(0).averageLevel());
    }

    @Test
    void クラン対戦のデュエルは取ったラウンドの数をスコアにし_平均レベルは全ラウンドのデッキで求める() {
        List<BattleLogEntry.Card> level16 = List.of(card(16, 16), card(16, 16), card(16, 16), card(16, 16),
                card(16, 16), card(16, 16), card(16, 16), card(16, 16));
        List<BattleLogEntry.Card> level14 = List.of(card(12, 14), card(12, 14), card(12, 14), card(12, 14),
                card(12, 14), card(12, 14), card(12, 14), card(12, 14));
        BattleLogEntry battle = clanWarDuel(
                duelist("#VIEWER", List.of(new BattleLogEntry.Round(3, level16, 1.5),
                        new BattleLogEntry.Round(1, level16, 2.5), new BattleLogEntry.Round(1, level16, 3.5))),
                duelist("#OPP1", List.of(new BattleLogEntry.Round(0, level16, 4.0),
                        new BattleLogEntry.Round(2, level14, 5.0), new BattleLogEntry.Round(2, level14, 6.0))));

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        // クラウンの合計は5-4だが、ラウンドは1勝2敗で負け。
        assertEquals(BattleResult.LOSE, summary.result());
        assertEquals(1, summary.selfScore());
        assertEquals(2, summary.opponentScore());
        assertTrue(summary.roundScore());
        // 24枚をまとめると8枚そろったデッキにならないが、ラウンドごとのデッキで求める。(16+14+14)/3
        assertEquals(44.0 / 3, summary.opponents().get(0).averageLevel(), 1e-9);
    }

    @Test
    void クラン対戦のデュエルの対戦詳細はラウンドごとにそれぞれの側から見たスコアと消費漏れを出す() {
        List<BattleLogEntry.Card> deck = List.of(card(16, 16), card(16, 16), card(16, 16), card(16, 16),
                card(16, 16), card(16, 16), card(16, 16), card(16, 16));
        BattleLogEntry battle = clanWarDuel(
                duelist("#VIEWER", List.of(new BattleLogEntry.Round(1, deck, 1.5), new BattleLogEntry.Round(0, deck, 2.5))),
                duelist("#OPP1", List.of(new BattleLogEntry.Round(3, deck, 4.0), new BattleLogEntry.Round(1, deck, 5.0))));

        BattleDetailView detail = viewMapper.toBattleDetail(battle, "#VIEWER", Map.of(), Locale.JAPANESE);

        ParticipantView viewer = detail.team().get(0);
        assertEquals(0, viewer.score());
        assertTrue(viewer.roundScore());
        // 公式APIの elixirLeaked は最後のラウンドの値なので、対戦全体としては出さない。
        assertNull(viewer.elixirLeaked());
        assertEquals(2, viewer.rounds().size());
        assertEquals(1, viewer.rounds().get(0).number());
        assertEquals(1, viewer.rounds().get(0).crowns());
        assertEquals(3, viewer.rounds().get(0).opponentCrowns());
        assertEquals(BattleResult.LOSE, viewer.rounds().get(0).result());
        assertEquals(1.5, viewer.rounds().get(0).elixirLeaked());
        assertEquals(16.0, viewer.rounds().get(0).meta().averageLevel());
        ParticipantView opponent = detail.opponents().get(0);
        assertEquals(2, opponent.score());
        assertEquals(BattleResult.WIN, opponent.rounds().get(1).result());
        assertEquals(1, opponent.rounds().get(1).crowns());
        assertEquals(0, opponent.rounds().get(1).opponentCrowns());
    }

    @Test
    void ラウンドの無い対戦の対戦詳細はクラウン数をスコアにする() {
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("Ladder"), List.of(participant("#VIEWER", "Viewer")),
                List.of(new BattleLogEntry.Participant("#OPP1", "Opp1", 2, List.of(), List.of(), null, 3.0)), null);

        BattleDetailView detail = viewMapper.toBattleDetail(battle, "#VIEWER", Map.of(), Locale.JAPANESE);

        assertEquals(1, detail.team().get(0).score());
        assertFalse(detail.team().get(0).roundScore());
        assertTrue(detail.team().get(0).rounds().isEmpty());
        assertEquals(3.0, detail.opponents().get(0).elixirLeaked());
    }

    @Test
    void 対戦履歴の自分のデッキは見ているプレイヤー本人のもので味方のものではない() {
        List<BattleLogEntry.Card> viewerDeck = List.of(card(14, 16), card(14, 16), card(14, 16), card(14, 16),
                card(12, 14), card(12, 14), card(9, 11), card(5, 8));
        BattleLogEntry battle = duel(List.of(
                new BattleLogEntry.Participant("#MATE", "Mate", 1, List.of(card(14, 16)), List.of(), null),
                new BattleLogEntry.Participant("#VIEWER", "Viewer", 1, viewerDeck, List.of(), null)));

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        assertEquals(8, summary.selfCards().size());
    }

    @Test
    void 対戦履歴には見ているプレイヤーのトロフィー増減を符号付きで出す() {
        when(labels.message(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        BattleLogEntry ladder = new BattleLogEntry("PvP", "20260101T000000.000Z", new BattleLogEntry.GameMode("Ladder"),
                List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1, List.of(), List.of(), -1030)),
                List.of(new BattleLogEntry.Participant("#OPP", "Opp", 3, List.of(), List.of(), 1030)), null);
        BattleLogEntry friendly = new BattleLogEntry("friendly", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("Friendly"), List.of(participant("#VIEWER", "Viewer")),
                List.of(participant("#OPP", "Opp")), null);

        List<BattleSummaryView> summaries = viewMapper.toBattleSummaries(List.of(ladder, friendly), "#VIEWER",
                Map.of(), Locale.JAPANESE);

        assertEquals(new TrophyChangeView("battlelog.change.trophies", "-1,030", false), summaries.get(0).trophyChange());
        assertNull(summaries.get(1).trophyChange());
        assertEquals(new TrophyChangeView("battlelog.change.trophies", "+1,030", true),
                viewMapper.toBattleDetail(ladder, "#VIEWER", Map.of(), Locale.JAPANESE).opponents().get(0).trophyChange());
    }

    @Test
    void 八枚そろっていないデッキの相手は平均レベルを出さない() {
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("Ladder"),
                List.of(participant("#VIEWER", "Viewer")), List.of(participant("#OPP1", "Opp1")), null);

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        assertNull(summary.opponents().get(0).averageLevel());
    }

    @Test
    void 二対二の相手は八枚そろっていても平均レベルを出さない() {
        List<BattleLogEntry.Card> deck = List.of(
                card(9, 16), card(9, 16), card(9, 16), card(9, 16),
                card(7, 14), card(7, 14), card(4, 11), card(1, 8));
        BattleLogEntry battle = new BattleLogEntry("PvP", "20260101T000000.000Z",
                new BattleLogEntry.GameMode("TeamVsTeam"),
                List.of(participant("#VIEWER", "Viewer"), participant("#MATE", "Mate")),
                List.of(new BattleLogEntry.Participant("#OPP1", "Opp1", 0, deck, List.of(), null),
                        new BattleLogEntry.Participant("#OPP2", "Opp2", 0, deck, List.of(), null)), null);

        BattleSummaryView summary = viewMapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE).get(0);

        assertTrue(summary.opponents().stream().allMatch(o -> o.averageLevel() == null));
    }

    @Test
    void クランランキングは対象クランだけ対戦トロフィーを持つ() {
        ClanRankingResponse.RankedClan withTrophies = new ClanRankingResponse.RankedClan("#A", "ClanA", 1, 140000, 50,
                null);
        ClanRankingResponse.RankedClan withoutTrophies = new ClanRankingResponse.RankedClan("#B", "ClanB", 2, 140000,
                50, null);

        List<ClanRankingRowView> rows = viewMapper.toClanRankingRows(List.of(withTrophies, withoutTrophies),
                Map.of("#A", 2196), Locale.JAPANESE);

        assertEquals(2196, rows.get(0).clanWarTrophies());
        assertNull(rows.get(1).clanWarTrophies());
    }

    @Test
    void エリクサーバッジは鏡が疑問符タワーユニットは無し() {
        List<CardCatalogGroupView> groups = viewMapper.toCardCatalog(List.of(
                new CardService.CardGroup("epic", List.of(
                        new CardsResponse.Card(1, "Mirror", 14, null, null, "epic", null),
                        new CardsResponse.Card(2, "Giant", 14, null, 5, "epic", null))),
                new CardService.CardGroup(null, List.of(
                        new CardsResponse.Card(9, "Tower Princess", 14, null, null, "common", null)))),
                Locale.JAPANESE);

        assertEquals("?", groups.get(0).cards().get(0).elixir().text());
        assertNull(groups.get(0).cards().get(0).elixirCost());
        assertEquals("5", groups.get(0).cards().get(1).elixir().text());
        assertNull(groups.get(1).cards().get(0).elixir());
    }

    @Test
    void カードの選択肢は読み仮名の五十音順に並べる() {
        Map<String, String> japanese = Map.of("Cannon", "大砲", "Knight", "ナイト", "Archers", "アーチャー");
        Map<String, String> readings = Map.of("Cannon", "タイホウ");
        when(labels.cardName(anyString(), any())).thenAnswer(invocation -> japanese.get(invocation.<String>getArgument(0)));
        when(labels.cardSortKey(anyString(), any())).thenAnswer(invocation -> readings.getOrDefault(
                invocation.<String>getArgument(0), japanese.get(invocation.<String>getArgument(0))));

        List<String> names = viewMapper.toCardOptions(List.of(
                        new CardsResponse.Card(1, "Cannon", 14, null, 3, "common", null),
                        new CardsResponse.Card(2, "Knight", 16, null, 3, "common", null),
                        new CardsResponse.Card(3, "Archers", 16, null, 3, "common", null)),
                Locale.JAPANESE).stream().map(CardOptionView::name).toList();

        // 読みが無いと漢字の「大砲」は仮名の後ろ(ナイトの後)に回る。
        assertEquals(List.of("アーチャー", "大砲", "ナイト"), names);
    }

    @Test
    void カードの絞り込みは選んだ枚数分の欄と空の欄を出し8枚で空の欄を出さない() {
        List<DeckFilterRowView> none = viewMapper.toDeckFilterRows(List.of(), 8);
        assertEquals(List.of(new DeckFilterRowView(null, List.of(), Set.of(), false)), none);

        List<DeckFilterRowView> two = viewMapper.toDeckFilterRows(List.of(5, 7), 8);
        assertEquals(List.of(
                new DeckFilterRowView(5, List.of(7), Set.of(7), false),
                new DeckFilterRowView(7, List.of(5), Set.of(5), false),
                new DeckFilterRowView(null, List.of(5, 7), Set.of(5, 7), true)), two);

        List<DeckFilterRowView> full = viewMapper.toDeckFilterRows(List.of(1, 2, 3, 4, 5, 6, 7, 8), 8);
        assertEquals(8, full.size());
        assertTrue(full.stream().allMatch(row -> row.cardId() != null));
    }

    @Test
    void カード一覧の絞り込み用の文字列は表示名と英語名と通称を含む() {
        when(labels.cardAlias("P.E.K.K.A", Locale.JAPANESE)).thenReturn("ペッカ");
        List<CardCatalogGroupView> groups = viewMapper.toCardCatalog(List.of(
                new CardService.CardGroup("epic", List.of(
                        new CardsResponse.Card(1, "P.E.K.K.A", 11, null, 7, "epic", null),
                        new CardsResponse.Card(2, "Knight", 16, null, 3, "common", null)))),
                Locale.JAPANESE);

        // 表示名はモックが英語名を素通しにしている。
        assertEquals("P.E.K.K.A P.E.K.K.A ペッカ", groups.get(0).cards().get(0).searchText());
        assertEquals("Knight Knight", groups.get(0).cards().get(1).searchText());
    }

    @Test
    void お気に入りプレイヤーは見つかった順位無し見つからない取得できないを区別する() {
        PlayerResponse.RankedSeasonResult ranked = new PlayerResponse.RankedSeasonResult(1, 4500, 12);
        PlayerResponse found = new PlayerResponse("#AAA", "太郎", 10, 5000, 5000, 1, 0, 0,
                new PlayerResponse.ClanRef("#CLAN", "償い"), List.of(), List.of(), ranked, null, null, List.of());
        PlayerResponse noRank = new PlayerResponse("#BBB", "次郎", 5, 1000, 1000, 0, 0, 0, null, List.of(), List.of(),
                new PlayerResponse.RankedSeasonResult(null, 0, null), null, null, List.of());

        List<FavoritePlayerView> rows = viewMapper.toFavoritePlayerRows(List.of(
                new FavoriteFetch.Found<>("AAA", "太郎(旧)", found),
                new FavoriteFetch.Found<>("BBB", "次郎", noRank),
                new FavoriteFetch.NotFound<>("CCC", "三郎"),
                new FavoriteFetch.Unavailable<>("DDD", "四郎")), Locale.JAPANESE);

        assertTrue(rows.get(0).found());
        assertEquals(4500, rows.get(0).ranked().rating());
        assertEquals("償い", rows.get(0).clanName());
        assertTrue(rows.get(1).found());
        assertNull(rows.get(1).ranked());
        assertFalse(rows.get(2).found());
        assertTrue(rows.get(2).notFound());
        assertEquals("三郎", rows.get(2).name());
        assertFalse(rows.get(3).found());
        assertFalse(rows.get(3).notFound());
    }

    @Test
    void 前回からの変化の元の値はランク戦の順位が無ければ順位もレーティングも持たない() {
        PlayerResponse ranked = new PlayerResponse("#AAA", "太郎", 10, 14000, 14000, 900, 400, 100, null,
                List.of(), List.of(), new PlayerResponse.RankedSeasonResult(7, 3100, 25), null, null, List.of());
        PlayerResponse noRank = new PlayerResponse("#BBB", "次郎", 5, 1000, 1000, 30, 20, 2, null,
                List.of(), List.of(), new PlayerResponse.RankedSeasonResult(3, 0, null), null, null, List.of());
        PlayerResponse noResult = new PlayerResponse("#CCC", "三郎", 1, 0, 0, 0, 0, 0, null,
                List.of(), List.of(), null, null, null, List.of());
        // シーズンの切り替え直後は、レーティングが0に戻っても前のシーズンの順位が残る。
        PlayerResponse justReset = new PlayerResponse("#DDD", "四郎", 16, 14000, 14000, 900, 400, 100, null,
                List.of(), List.of(), new PlayerResponse.RankedSeasonResult(1, 0, 1), null, null, List.of());

        Instant now = Instant.parse("2026-10-15T00:00:00Z");
        assertEquals(new PlayerProgressView(14000, 900, 400, 25, 3100, "2026-10"), viewMapper.toPlayerProgress(ranked, now));
        assertEquals(new PlayerProgressView(1000, 30, 20, null, null, "2026-10"), viewMapper.toPlayerProgress(noRank, now));
        assertEquals(new PlayerProgressView(0, 0, 0, null, null, "2026-10"), viewMapper.toPlayerProgress(noResult, now));
        assertEquals(new PlayerProgressView(14000, 900, 400, null, null, "2026-10"),
                viewMapper.toPlayerProgress(justReset, now));
    }

    @Test
    void バランス調整の値は言語ごとの書き方にし_分と秒は公式の記事が分けたときだけ分ける() {
        assertEquals("1,210", ViewMapper.balanceValue("1210", labels, Locale.ENGLISH));
        assertEquals("5,5", ViewMapper.balanceValue("5.5", labels, Locale.GERMAN));
        assertEquals("1.5秒", ViewMapper.balanceValue("1.5s", labels, Locale.JAPANESE));
        assertEquals("0.93s", ViewMapper.balanceValue("0.93s", labels, Locale.ENGLISH));
        assertEquals("1分33秒", ViewMapper.balanceValue("1m33s", labels, Locale.JAPANESE));
        assertEquals("1m 33s", ViewMapper.balanceValue("1m33s", labels, Locale.ENGLISH));
        assertEquals("76秒", ViewMapper.balanceValue("76s", labels, Locale.JAPANESE));
        assertEquals("76s", ViewMapper.balanceValue("76s", labels, Locale.ENGLISH));
    }

    @Test
    void バランス調整の割合と回数は言語ごとの書き方にする() {
        assertEquals("15%", ViewMapper.balanceValue("15%", labels, Locale.ENGLISH));
        assertEquals("%15", ViewMapper.balanceValue("15%", labels, Locale.forLanguageTag("tr")));
        assertEquals("12,5 %", ViewMapper.balanceValue("12.5%", labels, Locale.GERMAN));
        assertEquals("1,179×2", ViewMapper.balanceValue("1179x2", labels, Locale.ENGLISH));
        assertEquals("179×2", ViewMapper.balanceValue("179x2", labels, Locale.JAPANESE));
    }

    @Test
    void バランス調整のマスは秒と取り違えず言語ごとの単位で出す() {
        // 単位の語と複数形は messages にあるので、本番と同じ ICU のメッセージソースで組み立てる。
        LabelResolver icu = new LabelResolver(IcuMessageSource.forBasename("messages"));
        assertEquals("0.5マス", ViewMapper.balanceValue("0.5tiles", icu, Locale.JAPANESE));
        assertEquals("0.4 tiles", ViewMapper.balanceValue("0.4tiles", icu, Locale.ENGLISH));
        assertEquals("1 tile", ViewMapper.balanceValue("1tiles", icu, Locale.ENGLISH));
        assertEquals("0,5 Felder", ViewMapper.balanceValue("0.5tiles", icu, Locale.GERMAN));
        assertEquals("0,5 клетки", ViewMapper.balanceValue("0.5tiles", icu, Locale.forLanguageTag("ru")));
    }

    @Test
    void バランス調整の数でない値はカードのステータスと同じゲームの言葉で出す() {
        LabelResolver icu = new LabelResolver(IcuMessageSource.forBasename("messages"));
        assertEquals("おそい", ViewMapper.balanceValue("TID_SPEED_2", icu, Locale.JAPANESE));
        assertEquals("Medium", ViewMapper.balanceValue("TID_SPEED_3", icu, Locale.ENGLISH));
    }

    // 値の書き間違い(数でも TID_ でもない値)は、画面を開くまで気付けず、開くと500になるため。
    @Test
    void 公開しているバランス調整の値はすべての言語で出せる() {
        LabelResolver icu = new LabelResolver(IcuMessageSource.forBasename("messages"));
        for (BalanceUpdate update : BalanceUpdate.parse(ClasspathFiles.lines("balance/changes.tsv"))) {
            for (BalanceUpdate.Change change : update.changes()) {
                if (!change.hasValues()) {
                    continue;
                }
                for (Locale locale : SupportedLanguages.SUPPORTED) {
                    assertFalse(ViewMapper.balanceValue(change.before(), icu, locale).isBlank(), change.toString());
                    assertFalse(ViewMapper.balanceValue(change.after(), icu, locale).isBlank(), change.toString());
                }
            }
        }
    }

    @Test
    void 前回からの変化のシーズンは切り替えの時刻で次の月になる() {
        PlayerResponse player = new PlayerResponse("#AAA", "太郎", 10, 14000, 14000, 900, 400, 100, null,
                List.of(), List.of(), new PlayerResponse.RankedSeasonResult(7, 3100, 25), null, null, List.of());

        assertEquals("2026-10", viewMapper.toPlayerProgress(player, Instant.parse("2026-11-02T08:59:59Z")).season());
        assertEquals("2026-11", viewMapper.toPlayerProgress(player, Instant.parse("2026-11-02T09:00:00Z")).season());
    }

    @Test
    void 個人ランキングは今シーズンでなければ表の上に理由を出し終わったシーズンは月を言語ごとに書く() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<PlayerRankingResponse.RankedPlayer> players = List.of(new PlayerRankingResponse.RankedPlayer(
                "#Y9R22RQ2", "Ian77", 3835, 1, null));
        PlayerRanking finished = new PlayerRanking(players, PlayerRanking.Status.FINISHED_SEASON, YearMonth.of(2026, 9));

        assertNull(mapper.toPlayerRanking(new PlayerRanking(players, PlayerRanking.Status.CURRENT_SEASON, null),
                Locale.JAPANESE).notice());
        assertEquals("今シーズンのランキングにはまだプレイヤーがいないため、前のシーズン(2026年9月)の最終順位を表示しています。",
                mapper.toPlayerRanking(finished, Locale.JAPANESE).notice());
        assertEquals(1, mapper.toPlayerRanking(finished, Locale.JAPANESE).rows().size());
        assertTrue(mapper.toPlayerRanking(finished, Locale.ENGLISH).notice()
                .contains("this season's ranking yet, so the final standings of the previous season (September 2026)"));
        assertTrue(mapper.toPlayerRanking(finished, Locale.forLanguageTag("ko")).notice().contains("지난 시즌(2026년 9월)"));
        PlayerRanking newSeason = PlayerRanking.newSeason(players);
        assertEquals("新しいシーズンが始まったばかりのため、今シーズンのランキングに入っているのはまだ1人です。",
                mapper.toPlayerRanking(newSeason, Locale.JAPANESE).notice());
        assertEquals("The new season has just started, so only 1 player is in this season's ranking so far.",
                mapper.toPlayerRanking(newSeason, Locale.ENGLISH).notice());
        assertTrue(mapper.toPlayerRanking(newSeason, Locale.forLanguageTag("ru")).notice().contains("только 1 игрок."));
        assertEquals("今シーズンのランキングには、まだプレイヤーがいません。",
                mapper.toPlayerRanking(PlayerRanking.empty(), Locale.JAPANESE).notice());
        assertEquals("ランキングを取得できませんでした。しばらく時間をおいてからお試しください。",
                mapper.toPlayerRanking(PlayerRanking.unavailable(), Locale.JAPANESE).notice());
    }

    @Test
    void 世界の今シーズンの順位には24時間前の記録との差を付け_終わったシーズンには付けない() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<PlayerRankingResponse.RankedPlayer> players = List.of(
                new PlayerRankingResponse.RankedPlayer("#A", "A", 3900, 1, null),
                new PlayerRankingResponse.RankedPlayer("#B", "B", 3800, 2, null),
                new PlayerRankingResponse.RankedPlayer("#C", "C", 3700, 3, null),
                new PlayerRankingResponse.RankedPlayer("#D", "D", 3600, 4, null));
        RankingSnapshot dayAgo = new RankingSnapshot(Instant.EPOCH, "2026-09", List.of(
                new RankingSnapshot.Entry(1, "#B", "B", 3850),
                new RankingSnapshot.Entry(2, "#A", "A", 3840),
                new RankingSnapshot.Entry(3, "#C", "C", 3700),
                new RankingSnapshot.Entry(4, "#X", "X", 3650)));

        PlayerRankingView view = mapper.toPlayerRanking(PlayerRanking.current(players), dayAgo, Locale.JAPANESE);

        assertTrue(view.showChange());
        assertEquals(new RankChangeView("▲1", "24時間で1位上がった", "up"), view.rows().get(0).change());
        assertEquals(new RankChangeView("▼1", "24時間で1位下がった", "down"), view.rows().get(1).change());
        assertEquals("same", view.rows().get(2).change().direction());
        assertEquals(new RankChangeView("NEW", "24時間前のランキングには載っていません", "new"),
                view.rows().get(3).change());
        assertEquals("Up 1 place in 24 hours",
                mapper.toPlayerRanking(PlayerRanking.current(players), dayAgo, Locale.ENGLISH).rows().get(0)
                        .change().label());

        PlayerRankingView finished = mapper.toPlayerRanking(
                PlayerRanking.finishedSeason(players, YearMonth.of(2026, 9)), dayAgo, Locale.JAPANESE);
        assertFalse(finished.showChange());
        assertNull(finished.rows().get(0).change());
        assertFalse(mapper.toPlayerRanking(PlayerRanking.current(players), Locale.JAPANESE).showChange());
    }

    @Test
    void ランキングの動きでは公式APIに見つからない人の名前だけ_どの欄でもリンクを付けない() {
        RankingSnapshot before = new RankingSnapshot(Instant.EPOCH, "2026-11", List.of(
                new RankingSnapshot.Entry(1, "#G0NE", "Gone", 3075),
                new RankingSnapshot.Entry(2, "#HERE", "Here", 2970),
                new RankingSnapshot.Entry(3, "#D0WN", "Down", 2960),
                new RankingSnapshot.Entry(4, "#UP", "Up", 2950)));
        RankingSnapshot after = new RankingSnapshot(Instant.EPOCH.plusSeconds(900), "2026-11", List.of(
                new RankingSnapshot.Entry(1, "#UP", "Up", 2980),
                new RankingSnapshot.Entry(2, "#D0WN", "Down", 2930)));
        RankingHistoryService.Report report = new RankingHistoryService.Report(null,
                RankingMovements.between(before, after, 3, 10),
                List.of(new LeaderHistory.Change(Instant.EPOCH, after.entries().get(0), before.entries().get(0))), null);

        RankingReportView view = viewMapper.toRankingReport(report, Set.of("#G0NE"), Locale.JAPANESE);

        assertEquals(new PlayerLinkView("Gone", null), view.leaderChanges().getFirst().previous());
        assertEquals(new PlayerLinkView("Up", "UP"), view.leaderChanges().getFirst().leader());
        assertEquals(List.of(
                new RankingReportView.DropoutRow(new PlayerLinkView("Gone", null), 1, null),
                new RankingReportView.DropoutRow(new PlayerLinkView("Here", "HERE"), 2, null)), view.dropouts());
        assertTrue(view.hasUnlistedDropouts());
    }

    @Test
    void 上位から外れても今のランキングに載っていれば_載らなくなった人がいるとは扱わない() {
        RankingSnapshot before = new RankingSnapshot(Instant.EPOCH, "2026-11", List.of(
                new RankingSnapshot.Entry(1, "#A", "A", 3000), new RankingSnapshot.Entry(2, "#B", "B", 2990)));
        RankingSnapshot after = new RankingSnapshot(Instant.EPOCH.plusSeconds(900), "2026-11", List.of(
                new RankingSnapshot.Entry(1, "#B", "B", 3010), new RankingSnapshot.Entry(2, "#A", "A", 3000)));

        RankingReportView view = viewMapper.toRankingReport(new RankingHistoryService.Report(null,
                RankingMovements.between(before, after, 1, 10), List.of(), null), Set.of(), Locale.JAPANESE);

        assertEquals(List.of(new RankingReportView.DropoutRow(new PlayerLinkView("A", "A"), 1, 2)), view.dropouts());
        assertFalse(view.hasUnlistedDropouts());
    }

    @Test
    void 公式APIに見つからないプレイヤーの文には今シーズンの最高順位か過去の最終順位を添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        WorldRankMark current = new WorldRankMark(1, null);
        WorldRankMark past = new WorldRankMark(45, YearMonth.of(2025, 11));

        assertEquals("このプレイヤーは、公式のデータに見つかりません。今シーズンの世界の最高順位は1位です。",
                mapper.toMissingPlayerMessage(current, Locale.JAPANESE));
        assertEquals("このプレイヤーは、公式のデータに見つかりません。2025年11月シーズンの世界の最終順位は45位です。",
                mapper.toMissingPlayerMessage(past, Locale.JAPANESE));
        assertEquals("This player can't be found in the official data. Best world rank this season: #1.",
                mapper.toMissingPlayerMessage(current, Locale.ENGLISH));
        assertEquals("Ce joueur est introuvable dans les données officielles. Meilleur classement mondial de cette saison : 1er.",
                mapper.toMissingPlayerMessage(current, Locale.FRENCH));
        assertEquals("Dieser Spieler ist in den offiziellen Daten nicht zu finden. "
                        + "Weltweite Endplatzierung in der Saison November 2025: Platz 45.",
                mapper.toMissingPlayerMessage(past, Locale.GERMAN));
    }

    @Test
    void クランの参加条件はタイプが分からなければラベルも空きも出さない() {
        when(labels.message(anyString(), any())).thenAnswer(invocation -> invocation.getArgument(0));
        ClanResponse open = new ClanResponse("#XXX", "償い", "", 120000, 0, 47, List.of(), "open", 6000, 800, null);
        ClanResponse unknown = new ClanResponse("#YYY", "謎", "", 120000, 0, 10, List.of(), "secret", 0, 0, null);

        assertEquals(new ClanJoinView("clan.type.open", 6000, null, 800, 3), viewMapper.toClanJoin(open, Locale.JAPANESE));
        assertEquals(new ClanJoinView(null, 0, null, 0, 0), viewMapper.toClanJoin(unknown, Locale.JAPANESE));
    }

    @Test
    void お気に入りクランは見つかった取得できないを区別する() {
        ClanResponse found = new ClanResponse("#XXX", "償い", "", 120000, 0, 40, List.of(), null, 0, 0, null);

        List<FavoriteClanView> rows = viewMapper.toFavoriteClanRows(List.of(
                new FavoriteFetch.Found<>("XXX", "償い", found),
                new FavoriteFetch.Unavailable<>("YYY", "不明")));

        assertTrue(rows.get(0).found());
        assertEquals(120000, rows.get(0).clanScore());
        assertEquals(40, rows.get(0).members());
        assertFalse(rows.get(1).found());
        assertEquals("不明", rows.get(1).name());
    }

    @Test
    void 進化とヒーローで使ったカードはその形の画像とラベルで出す() {
        when(labels.message("card.evolution", Locale.JAPANESE)).thenReturn("限界突破");
        when(labels.message("card.hero", Locale.JAPANESE)).thenReturn("ヒーロー");
        BattleLogEntry.IconUrls icons = new BattleLogEntry.IconUrls("normal.png", "evolution.png", "hero.png");
        List<BattleLogEntry.Card> cards = List.of(
                new BattleLogEntry.Card(1, "Knight", 16, 16, 3, 1, icons),
                new BattleLogEntry.Card(2, "Knight", 16, 16, 3, 2, icons),
                new BattleLogEntry.Card(3, "Knight", 16, 16, 3, null, icons));
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1, cards, List.of(), null)));

        List<CardView> views = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards();

        assertEquals("evolution.png", views.get(0).iconUrl());
        assertEquals("限界突破", views.get(0).formLabel());
        assertEquals("form-evolution", views.get(0).formClass());
        assertEquals("hero.png", views.get(1).iconUrl());
        assertEquals("ヒーロー", views.get(1).formLabel());
        assertEquals("normal.png", views.get(2).iconUrl());
        assertNull(views.get(2).formLabel());
        assertNull(views.get(2).formClass());
    }

    @Test
    void 形の画像が無いカードは通常の画像で出す() {
        BattleLogEntry.IconUrls icons = new BattleLogEntry.IconUrls("normal.png", null, null);
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Zap", 16, 16, 2, 1, icons)), List.of(), null)));

        CardView view = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards().get(0);

        assertEquals("normal.png", view.iconUrl());
        assertEquals(CardForm.EVOLUTION, view.form());
    }

    @Test
    void 置き場所にまだ無い形の画像はデッキでは通常の画像にしカード詳細では出さない() {
        when(cardImages.formIcon("Electro Giant", CardForm.EVOLUTION, "evolution.png")).thenReturn(null);
        BattleLogEntry.IconUrls icons = new BattleLogEntry.IconUrls("normal.png", "evolution.png", "hero.png");
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Electro Giant", 16, 16, 7, 1, icons)), List.of(), null)));
        CardsResponse.Card card = new CardsResponse.Card(1, "Electro Giant", 16, 3, 7, "epic",
                new CardsResponse.Card.IconUrls("normal.png", "evolution.png", "hero.png"));

        CardView inDeck = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards().get(0);
        CardDetailView detail = viewMapper.toCardDetail(card, stats(), Locale.JAPANESE);

        assertEquals("normal.png", inDeck.iconUrl());
        assertEquals(CardForm.EVOLUTION, inDeck.form());
        assertNull(detail.evolutionIconUrl());
        assertEquals("hero.png", detail.heroIconUrl());
    }

    @Test
    void 公式APIに形の画像が無くても代わりの画像があればデッキとカード詳細に出す() {
        when(cardImages.formIcon("Giant", CardForm.EVOLUTION, null)).thenReturn(icon("/images/cards/giant-evolution.png"));
        BattleLogEntry.IconUrls icons = new BattleLogEntry.IconUrls("normal.png", null, "hero.png");
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Giant", 14, 14, 5, 1, icons)), List.of(), null)));
        CardsResponse.Card card = new CardsResponse.Card(1, "Giant", 14, 2, 5, "rare",
                new CardsResponse.Card.IconUrls("normal.png", null, "hero.png"));

        CardView inDeck = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards().get(0);
        CardDetailView detail = viewMapper.toCardDetail(card, stats(), Locale.JAPANESE);

        assertEquals("/images/cards/giant-evolution.png", inDeck.iconUrl());
        assertEquals("/images/cards/giant-evolution.png", detail.evolutionIconUrl());
        assertEquals("hero.png", detail.heroIconUrl());
    }

    @Test
    void 新カードの通常の画像が置き場所に無ければデッキとカード詳細に代わりの画像を出す() {
        when(cardImages.normalIcon("Barbarian King", "king.png")).thenReturn(icon("/images/cards/barbarian-king.png"));
        BattleLogEntry.IconUrls icons = new BattleLogEntry.IconUrls("king.png", null, null);
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Barbarian King", 6, 6, 7, 0, icons)), List.of(), null)));
        CardsResponse.Card card = new CardsResponse.Card(1, "Barbarian King", 6, null, 7, "champion",
                new CardsResponse.Card.IconUrls("king.png", null, null));

        CardView inDeck = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0).cards().get(0);
        CardDetailView detail = viewMapper.toCardDetail(card, stats(), Locale.JAPANESE);

        assertEquals("/images/cards/barbarian-king.png", inDeck.iconUrl());
        assertEquals("/images/cards/barbarian-king.png", detail.iconUrl());
    }

    @Test
    void デッキのカードにはエリクサーを付けタワーユニットには付けない() {
        BattleLogEntry battle = duel(List.of(new BattleLogEntry.Participant("#VIEWER", "Viewer", 1,
                List.of(new BattleLogEntry.Card(1, "Knight", 16, 16, 3, null, null),
                        new BattleLogEntry.Card(2, "Mirror", 14, 14, null, null, null)),
                List.of(new BattleLogEntry.Card(159000000, "Tower Princess", 16, 16, null, null, null)), null)));

        ParticipantView viewer = viewMapper.toBattleDetail(battle, "viewer", Map.of(), Locale.JAPANESE).team().get(0);

        assertEquals("3", viewer.cards().get(0).elixir().text());
        // 鏡のようにコストが固定でないカードは "?"。
        assertEquals("?", viewer.cards().get(1).elixir().text());
        assertNull(viewer.supportCards().get(0).elixir());
    }

    @Test
    void トッププレイヤーのデッキは集計した形の画像で出す() {
        CardsResponse.Card knight = new CardsResponse.Card(26000000, "Knight", 16, 3, 3, "common",
                new CardsResponse.Card.IconUrls("normal.png", "evolution.png", "hero.png"));
        TopDecks.SampledDeck deck = new TopDecks.SampledDeck(List.of(26000000, 26000000), null,
                new TopDecks.Player("#A", "Miku", 1, 2887, List.of(16, 16), null,
                        List.of(CardForm.HERO, CardForm.NORMAL)));

        TopPlayerDeckView view = viewMapper.toTopPlayerDeck(deck, Map.of(26000000, knight), Locale.JAPANESE);

        assertEquals("hero.png", view.cards().get(0).iconUrl());
        assertEquals("normal.png", view.cards().get(1).iconUrl());
        assertEquals("3", view.cards().get(0).elixir().text());
    }

    @Test
    void 解説には同じ画面の一覧のカードを上から入れ_一覧が無ければその文を出さない() {
        CardGuide guide = CardGuide.parse(List.of("title: t", "heading: h", "note: n", "## 使い方のコツ",
                "{partner1}({partnerRate1}%)と組む人が多く見られます。", "手で書いた文",
                "## 対策", "- {weak1}などが苦手", "- 手で書いた項目"));
        CardUsageView usage = new CardUsageView(7.9, 79, 1000, 12, 121, null, null,
                List.of(new CardUsageView.PartnerView(1, "スケルトン", null, 68),
                        new CardUsageView.PartnerView(2, "ローリングウッド", null, 61)));
        CardMatchupsView matchups = new CardMatchupsView(2000, 48, 1000, 100, null, null,
                List.of(new CardMatchupsView.OpponentView(3, "ゴーレム", null, 200, 60)),
                List.of(new CardMatchupsView.OpponentView(4, "ロイヤルデリバリー", null, 443, 30)));

        CardGuide filled = viewMapper.toCardGuide(guide, usage, matchups);
        assertEquals("スケルトン(68%)と組む人が多く見られます。", filled.sections().get(0).blocks().get(0).text());
        assertEquals(List.of("ロイヤルデリバリーなどが苦手", "手で書いた項目"),
                filled.sections().get(1).blocks().get(0).items());

        CardGuide beforeCollection = viewMapper.toCardGuide(guide, null, null);
        assertEquals("手で書いた文", beforeCollection.sections().get(0).blocks().get(0).text());
        assertEquals(List.of("手で書いた項目"), beforeCollection.sections().get(1).blocks().get(0).items());
    }

    @Test
    void 世界の上位に入ったことがある相手には印を付け_過去の最終順位ならシーズンを説明に出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        BattleLogEntry battle = new BattleLogEntry("pathOfLegend", "20261014T000000.000Z",
                new BattleLogEntry.GameMode("Ranked1v1_NewArena"), List.of(participant("#VIEWER", "Viewer")),
                List.of(participant("#riv1", "Riv1")), null, 2);
        Map<String, WorldRankMark> marks = Map.of("#RIV1", new WorldRankMark(45, YearMonth.of(2024, 3)),
                "#VIEWER", new WorldRankMark(123, null));

        WorldRankMarkView opponent = mapper.toBattleSummaries(List.of(battle), "#VIEWER", marks, Locale.JAPANESE)
                .getFirst().opponents().getFirst().worldRank();
        assertEquals("元世界45位", opponent.label());
        assertEquals("2024年3月シーズンの世界の最終順位", opponent.title());

        BattleDetailView detail = mapper.toBattleDetail(battle, "#VIEWER", marks, Locale.JAPANESE);
        assertEquals("最高 世界123位", detail.team().getFirst().worldRank().label());
        assertEquals("今シーズンの世界の最高順位", detail.team().getFirst().worldRank().title());
        assertNull(mapper.toBattleSummaries(List.of(battle), "#VIEWER", Map.of(), Locale.JAPANESE)
                .getFirst().opponents().getFirst().worldRank());
    }

    @Test
    void ランク戦の対戦はモード名にその対戦のリーグを添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        BattleLogEntry ranked = new BattleLogEntry("pathOfLegend", "20261014T000000.000Z",
                new BattleLogEntry.GameMode("Ranked1v1_NewArena"), List.of(participant("#VIEWER", "Viewer")),
                List.of(participant("#OPP1", "Opp1")), null, 2);
        BattleLogEntry unknownLeague = new BattleLogEntry("pathOfLegend", "20261014T000000.000Z",
                new BattleLogEntry.GameMode("Ranked1v1_NewArena"), List.of(participant("#VIEWER", "Viewer")),
                List.of(participant("#OPP1", "Opp1")), null, 9);

        List<BattleSummaryView> rows = mapper.toBattleSummaries(List.of(ranked, unknownLeague), "#VIEWER", Map.of(), Locale.JAPANESE);

        assertEquals("ランク戦(マスターII)", rows.get(0).gameMode());
        assertEquals("ランク戦", rows.get(1).gameMode());
        assertTrue(mapper.toBattleSummaries(List.of(new BattleLogEntry("pathOfLegend", "20261014T000000.000Z",
                new BattleLogEntry.GameMode("Ranked1v1_NewArena"), List.of(participant("#VIEWER", "Viewer")),
                List.of(participant("#OPP1", "Opp1")), null, 7)), "#VIEWER", Map.of(), Locale.ENGLISH)
                .getFirst().gameMode().endsWith(" (Ultimate Champion)"));
        assertEquals("フレンドバトル", mapper.toBattleSummaries(List.of(new BattleLogEntry("friendly",
                "20261014T000000.000Z", new BattleLogEntry.GameMode("Friendly"),
                List.of(participant("#VIEWER", "Viewer")), List.of(participant("#OPP1", "Opp1")), null, 1)),
                "#VIEWER", Map.of(), Locale.JAPANESE).getFirst().gameMode());
    }

    @Test
    void 日ごとの記録の材料は時刻と勝敗と増減の数字だけにする() {
        DailyBattles daily = new DailyBattles(Instant.ofEpochSecond(1000), Instant.ofEpochSecond(5000), List.of(
                new DailyBattles.Battle(Instant.ofEpochSecond(2000), BattleResult.WIN,
                        new TrophyChange(TrophyChange.Kind.TROPHIES, 30)),
                new DailyBattles.Battle(Instant.ofEpochSecond(3000), BattleResult.LOSE,
                        new TrophyChange(TrophyChange.Kind.RATING, -21)),
                new DailyBattles.Battle(Instant.ofEpochSecond(4000), BattleResult.DRAW, null)));

        assertEquals(new DailyRecordView(1000L, 5000L, "[[2000,1,30,null],[3000,-1,null,-21],[4000,0,null,null]]"),
                viewMapper.toDailyRecord(daily));
        assertEquals("[]", viewMapper.toDailyRecord(
                new DailyBattles(Instant.ofEpochSecond(1000), Instant.ofEpochSecond(5000), List.of())).battlesJson());
        assertEquals(DailyRecordView.NO_BATTLES, viewMapper.toDailyRecord(null));
    }

    @Test
    void 二人の見比べは項目ごとに良いほうに印を付け_値の無い人は横線にする() {
        PlayerComparison.Side left = new PlayerComparison.Side(
                new PlayerResponse("#AAA", "<c2>太郎</c>", 15, 14000, 14000, 5613, 4387, 2100, null, List.of(), List.of(),
                        null, null, new PlayerResponse.RankedSeasonResult(10, 2900, 310), List.of()),
                new RankedStanding(RankedLeague.TOP, 25, 3100), recentStats(18, 11, 1),
                new DailyBattles(Instant.ofEpochSecond(1000), Instant.ofEpochSecond(2000), List.of()));
        PlayerComparison.Side right = new PlayerComparison.Side(
                new PlayerResponse("#BBB", "次郎", 12, 14000, 14000, 0, 0, 2200, null, List.of(), List.of(),
                        null, null, null, List.of()),
                null, recentStats(0, 0, 0), null);

        PlayerComparisonView view = mapperWithMessages()
                .toPlayerComparison(new PlayerComparison(left, right), Locale.JAPANESE);

        assertEquals(List.of(
                new PlayerComparisonView.PlayerView("AAA", "#AAA", "太郎", new DailyRecordView(1000L, 2000L, "[]")),
                new PlayerComparisonView.PlayerView("BBB", "#BBB", "次郎", DailyRecordView.NO_BATTLES)), view.players());
        assertEquals(List.of(
                new RowView("現在トロフィー", List.of(cell("14,000"), cell("14,000"))),
                new RowView("ランク戦(今シーズン)", List.of(better("世界25位", "レーティング 3,100"), cell("—")))),
                view.standings());
        assertEquals(List.of(
                new RowView("直近の戦績", List.of(cell("18勝11敗", "勝率60%", "(引き分け1)"), cell("0勝0敗"))),
                new RowView("通算の勝率", List.of(cell("56.1%", "5,613勝4,387敗"), cell("—"))),
                new RowView("3クラウン勝利数", List.of(cell("2,100"), better("2,200"))),
                new RowView("ランク戦(過去シーズンの最高)", List.of(better("世界310位", "レーティング 2,900"), cell("—")))),
                view.records());
    }

    @Test
    void 二人の見比べは2人とも値の無いランク戦の行を出さず_対戦履歴を取れなかった人の今日の材料は空にする() {
        PlayerComparison.Side side = new PlayerComparison.Side(rankedPlayer(9000, null), null, null, null);

        PlayerComparisonView view = mapperWithMessages()
                .toPlayerComparison(new PlayerComparison(side, side), Locale.JAPANESE);

        assertEquals(DailyRecordView.UNAVAILABLE, view.players().getFirst().daily());
        assertEquals(List.of("現在トロフィー"), view.standings().stream().map(RowView::label).toList());
        assertEquals(List.of("直近の戦績", "通算の勝率", "3クラウン勝利数"),
                view.records().stream().map(RowView::label).toList());
        assertEquals(List.of(cell("—"), cell("—")), view.records().getFirst().cells());
    }

    private static CellView cell(String value, String... notes) {
        return new CellView(value, List.of(notes), false);
    }

    private static CellView better(String value, String... notes) {
        return new CellView(value, List.of(notes), true);
    }

    private static ViewMapper mapperWithMessages() {
        return new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
    }

    private static PlayerBattleStats recentStats(int wins, int losses, int draws) {
        return new PlayerBattleStats(wins + losses + draws, wins, losses, draws, 0, 0, false, List.of(), List.of());
    }

    @Test
    void 今シーズンのランク戦は世界の順位を出し_順位の無い人にはリーグを出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));

        assertEquals(new RankedStandingView("世界25位", 3100), mapper.toCurrentRanked(
                rankedPlayer(14000, new PlayerResponse.RankedSeasonResult(7, 3100, 25)), Locale.JAPANESE));
        assertEquals(new RankedStandingView("マスターIII", null), mapper.toCurrentRanked(
                rankedPlayer(14000, new PlayerResponse.RankedSeasonResult(3, 0, null)), Locale.JAPANESE));
        assertEquals(new RankedStandingView("天界", 1650), mapper.toCurrentRanked(
                rankedPlayer(14000, new PlayerResponse.RankedSeasonResult(7, 1650, null)), Locale.JAPANESE));
        assertEquals(new RankedStandingView("マスターI", null), mapper.toCurrentRanked(
                rankedPlayer(14000, new PlayerResponse.RankedSeasonResult(1, 0, null)), Locale.JAPANESE));
        // シーズンの切り替え直後は、レーティングが0に戻っても前のシーズンの順位が残る。
        assertEquals(new RankedStandingView("マスターI", null), mapper.toCurrentRanked(
                rankedPlayer(14000, new PlayerResponse.RankedSeasonResult(1, 0, 25)), Locale.JAPANESE));
        assertNull(mapper.toCurrentRanked(
                rankedPlayer(9000, new PlayerResponse.RankedSeasonResult(1, 0, null)), Locale.JAPANESE));
        assertNull(mapper.toCurrentRanked(rankedPlayer(14000, null), Locale.JAPANESE));
    }

    private static PlayerResponse rankedPlayer(int trophies, PlayerResponse.RankedSeasonResult current) {
        return new PlayerResponse("#AAA", "太郎", 10, trophies, trophies, 900, 400, 100, null,
                List.of(), List.of(), current, null, null, List.of());
    }

    private static BattleLogEntry.Card card(int level, int maxLevel) {
        return new BattleLogEntry.Card(1, "Card", level, maxLevel, 3, null, null);
    }

    private static BattleLogEntry duel(List<BattleLogEntry.Participant> team) {
        return new BattleLogEntry("PvP", "20260101T000000.000Z", new BattleLogEntry.GameMode("TeamVsTeam"),
                team, List.of(participant("#OPP1", "Opp1"), participant("#OPP2", "Opp2")), null);
    }

    private static BattleLogEntry clanWarDuel(BattleLogEntry.Participant viewer, BattleLogEntry.Participant opponent) {
        return new BattleLogEntry("riverRaceDuel", "20260101T000000.000Z", new BattleLogEntry.GameMode("CW_Duel_1v1"),
                List.of(viewer), List.of(opponent), null);
    }

    /** 公式APIと同じく、crowns は全ラウンドの合計、cards は全ラウンドのデッキをつなげたもの、elixirLeaked は最後のラウンドの値。 */
    private static BattleLogEntry.Participant duelist(String tag, List<BattleLogEntry.Round> rounds) {
        return new BattleLogEntry.Participant(tag, tag, rounds.stream().mapToInt(BattleLogEntry.Round::crowns).sum(),
                rounds.stream().flatMap(round -> round.cards().stream()).toList(), List.of(), null,
                rounds.get(rounds.size() - 1).elixirLeaked(), rounds);
    }

    private static BattleLogEntry boatBattle(String side) {
        return new BattleLogEntry("boatBattle", "20260101T000000.000Z", new BattleLogEntry.GameMode("ClanWar_BoatBattle"),
                List.of(participant("#VIEWER", "Viewer")), List.of(participant("#OPP1", "Opp1")), side);
    }

    private static BattleLogEntry.Participant participant(String tag, String name) {
        return new BattleLogEntry.Participant(tag, name, 1, List.of(), List.of(), null);
    }

    @Test
    void 順位の推移の縦軸は目盛りが4本以内になる間隔で上端と下端をそろえる() {
        assertEquals(new ViewMapper.RankAxis(1, 1000, 500), ViewMapper.rankAxis(3, 950));
        assertEquals(new ViewMapper.RankAxis(120, 180, 20), ViewMapper.rankAxis(120, 180));
        assertEquals(new ViewMapper.RankAxis(1, 5, 1), ViewMapper.rankAxis(1, 5));
        assertEquals(new ViewMapper.RankAxis(7, 8, 1), ViewMapper.rankAxis(7, 7));
    }

    @Test
    void 今シーズンの最高順位がランキングに1000人そろう前のものなら当時の人数を添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        SeasonRankLog.Point early = new SeasonRankLog.Point(Instant.parse("2026-10-07T12:46:00Z"), 75, 1749, 133);
        SeasonRankLog.Point later = new SeasonRankLog.Point(Instant.parse("2026-10-16T13:16:00Z"), 223, 2338, 1000);
        SeasonRankLog.Point best = new SeasonRankLog.Point(Instant.parse("2026-10-16T14:16:00Z"), 60, 2500, 1000);

        SeasonRankLog.History history = new SeasonRankLog.History(List.of(early, later), true);

        assertEquals("今シーズンの最高は75位(10/7・当時133人中)", mapper.toRankHistory(history, Locale.JAPANESE).best());
        assertEquals("Best this season: #75 (10/7, when only 133 players were ranked)",
                mapper.toRankHistory(history, Locale.ENGLISH).best());
        assertEquals("今シーズンの最高は60位(10/16)", mapper.toRankHistory(
                new SeasonRankLog.History(List.of(early, later, best), true), Locale.JAPANESE).best());
    }

    @Test
    void 順位の推移の右端は_最新の記録に載っていない人なら最後に載った日付を付ける() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<SeasonRankLog.Point> points = List.of(
                new SeasonRankLog.Point(Instant.parse("2026-12-21T10:46:00Z"), 5, 3400, 1000),
                new SeasonRankLog.Point(Instant.parse("2026-12-22T11:46:00Z"), 3, 3450, 1000));
        SeasonRankLog.History listed = new SeasonRankLog.History(points, true);
        SeasonRankLog.History unlisted = new SeasonRankLog.History(points, false);

        assertEquals("世界3位", mapper.toRankHistory(listed, Locale.JAPANESE).endLabel());
        assertEquals("12/22 世界3位", mapper.toRankHistory(unlisted, Locale.JAPANESE).endLabel());
        assertEquals("#3 worldwide (12/22)", mapper.toRankHistory(unlisted, Locale.ENGLISH).endLabel());
        assertEquals("Weltweit Platz 3 (22.12.)", mapper.toRankHistory(unlisted, Locale.GERMAN).endLabel());
        assertEquals("3e mondial (22/12)", mapper.toRankHistory(unlisted, Locale.FRENCH).endLabel());
    }

    @Test
    void 同じデッキの世界ランカーは8枚とも同じでなければ違うカードの名前を添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<Integer> deck = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        Map<Integer, CardsResponse.Card> cards = Map.of(1, new CardsResponse.Card(1, "Knight", 16, null, 3,
                "common", null));

        assertEquals("世界のトッププレイヤー950人のうち12人が、8枚とも同じデッキを使っています。",
                mapper.toSimilarDecks(new SimilarDecks(deck, 12, 950, false), deck, cards, Locale.JAPANESE).text());
        assertEquals("Of 950 top players worldwide, 1 uses the same 7 cards (all except ⁨Knight⁩).",
                mapper.toSimilarDecks(new SimilarDecks(deck.subList(1, 8), 1, 950, true), deck, cards,
                        Locale.ENGLISH).text());
    }

    @Test
    void 今週まだ攻撃していないメンバーは表と分けて名前だけ並べる() {
        ClanWarParticipation war = new ClanWarParticipation(true, List.of(
                new ClanWarParticipation.Member("#AAA", "A", 0, 0),
                new ClanWarParticipation.Member("#BBB", "B", 0, 4),
                new ClanWarParticipation.Member("#CCC", "C", 4, 8)));

        ClanWarView view = viewMapper.toClanWar(war);

        assertEquals(List.of("B", "C"), view.members().stream().map(ClanWarView.MemberView::name).toList());
        assertEquals(List.of("A"), view.notAttackedThisWeek().stream().map(ClanWarView.MemberView::name).toList());
        assertEquals(3, view.memberCount());
    }

    @Test
    void 使用率ランキングは約1週間前の集計からの増減を表示どおりの値の差で出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<CardService.CardGroup> groups = List.of(new CardService.CardGroup("common", List.of(
                new CardsResponse.Card(1, "Knight", 14, null, 3, "common", null),
                new CardsResponse.Card(2, "Archers", 14, null, 3, "common", null),
                new CardsResponse.Card(3, "Giant", 14, null, 5, "rare", null))));
        // 今: Knight 2/3=66.7%・Archers 1/3=33.3%・Giant 1/3=33.3%。1週間前: Knight 1/2=50.0%・Archers 1/2=50.0%・Giant 1/2=50.0%
        CardUsage now = CardUsage.of(decks("2026-10-18T19:15:00Z", List.of(1, 2), List.of(1, 3), List.of(9)));
        CardUsage weekAgo = CardUsage.of(decks("2026-10-11T12:18:18Z", List.of(1, 2), List.of(3)));

        List<CardCatalogItemView> cards = mapper.toCardUsageRanking(groups, now, weekAgo, Locale.JAPANESE).get(0).cards();

        assertEquals("▲16.7", cards.get(0).usageChange().text());
        assertEquals("1週間前より16.7ポイント増", cards.get(0).usageChange().label());
        assertEquals("up", cards.get(0).usageChange().direction());
        assertEquals("▼16.7", cards.get(1).usageChange().text());
        assertEquals("down", cards.get(1).usageChange().direction());
        assertEquals("▲16,7", mapper.toCardUsageRanking(groups, now, weekAgo, Locale.GERMAN).get(0).cards().get(0)
                .usageChange().text());
        assertEquals("▲16.7", mapper.toCardUsageRanking(groups, now, weekAgo, Locale.ENGLISH).get(0).cards().get(0)
                .usageChange().text());
        assertNull(mapper.toCardUsageRanking(groups, now, null, Locale.JAPANESE).get(0).cards().get(0).usageChange());
        assertEquals("▲▼は、約1週間前(10月11日)の集計と比べた使用率の増減(ポイント)です。",
                mapper.usageChangeNotice(weekAgo, Locale.JAPANESE));
    }

    @Test
    void 使用率が変わらなければ増減なしとして出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<CardService.CardGroup> groups = List.of(new CardService.CardGroup("common", List.of(
                new CardsResponse.Card(1, "Knight", 14, null, 3, "common", null))));
        CardUsage now = CardUsage.of(decks("2026-10-18T19:15:00Z", List.of(1), List.of(2)));
        CardUsage weekAgo = CardUsage.of(decks("2026-10-11T12:18:18Z", List.of(1), List.of(2), List.of(1), List.of(3)));

        CardCatalogItemView knight = mapper.toCardUsageRanking(groups, now, weekAgo, Locale.JAPANESE).get(0).cards().get(0);

        assertEquals("±0", knight.usageChange().text());
        assertEquals("1週間前と同じ", knight.usageChange().label());
        assertEquals("same", knight.usageChange().direction());
    }

    @SafeVarargs
    private static TopDecks decks(String collectedAt, List<Integer>... cardIds) {
        return new TopDecks(Instant.parse(collectedAt), Arrays.stream(cardIds)
                .map(ids -> new TopDecks.SampledDeck(ids, null, new TopDecks.Player("#ABC", "Miku", 1, 2887,
                        ids.stream().map(id -> 16).toList(), 16)))
                .toList(), null);
    }

    @Test
    void 勝率のデッキは表示する勝率の目安が50パーセント未満の最初の1件の前にだけ区切りを出す() {
        DeckWinRates.TopPlayer top = new DeckWinRates.TopPlayer("#ABC", "Miku", 1);
        List<DeckWinRates.DeckRecord> decks = List.of(winRateDeck(60, 100, top), winRateDeck(199, 400, top),
                winRateDeck(190, 400, top), winRateDeck(40, 100, null));

        List<WinRateDeckView> views = viewMapper.toWinRateDecks(decks, Map.of(), Locale.JAPANESE);

        // 100勝100敗を足した率。2件目は49.8%だが、画面には50%と出る。
        assertEquals(List.of(53, 50, 48, 47), views.stream().map(WinRateDeckView::winRatePercent).toList());
        assertEquals(List.of(false, false, true, false), views.stream().map(WinRateDeckView::firstBelowHalf).toList());
        assertEquals(new WinRateDeckView.TopPlayerView(1, "Miku", "ABC"), views.getFirst().top());
        assertNull(views.getLast().top());
    }

    /** カードを片方だけが、1人1戦ずつ使った100戦。 */
    private static List<TopBattle> battlesWith(int cardId, int wins) {
        return IntStream.range(0, 100)
                .mapToObj(i -> new TopBattle(Instant.parse("2026-12-08T00:00:00Z"),
                        new TopBattle.Side("#P" + i, List.of(cardId), i < wins ? 1 : 0, 2.0),
                        new TopBattle.Side("#X", List.of(9), i < wins ? 0 : 1, 2.0)))
                .toList();
    }

    @Test
    void バランス調整のカードの勝率は_はっきりした差だけポイントで出し_対戦が足りなければ出さない() {
        BalanceUpdate update = BalanceUpdate.parse(List.of("update\t2026-12-08\thttps://example.com",
                "change\tKnight\tnormal\tbuff\tdamage\t1\t2\t3",
                "change\tArchers\tnormal\tbuff\tdamage\t1\t2\t3",
                "change\tGiant\tnormal\tbuff\tdamage\t1\t2\t3")).getFirst();
        Map<String, CardsResponse.Card> cards = Map.of(
                "Knight", new CardsResponse.Card(1, "Knight", 14, null, 3, "common", null),
                "Archers", new CardsResponse.Card(2, "Archers", 14, null, 3, "common", null),
                "Giant", new CardsResponse.Card(3, "Giant", 14, null, 5, "rare", null));
        BalanceWinRates.Periods periods = BalanceWinRates.Periods.of(update.date(), null, null);
        BalanceWinRates.Tally tally = new BalanceWinRates.Tally(Map.of(1, periods, 2, periods, 3, periods));
        LocalDate before = update.date().minusDays(1);
        LocalDate after = update.date().plusDays(3);
        tally.add(before, battlesWith(1, 40));
        tally.add(before, battlesWith(2, 50));
        tally.add(after, battlesWith(1, 61));
        tally.add(after, battlesWith(2, 53));
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));

        BalanceUpdateView ja = mapper.toBalanceUpdate(update, BalanceUsage.current(update, null), tally.result(), cards,
                Locale.JAPANESE);

        List<BalanceUpdateView.CardChangeView> changes = ja.groups().getFirst().cards();
        assertEquals("世界トップ層での勝率: 調整前7日間 40.0% → 調整後3日間 61.0%(+21.0ポイント)", changes.get(0).winRate());
        assertEquals("世界トップ層での勝率: 調整前7日間 50.0% → 調整後3日間 53.0%(差は誤差の範囲)", changes.get(1).winRate());
        assertNull(changes.get(2).winRate());
        assertTrue(ja.showWinRateNotice());

        BalanceUpdateView de = mapper.toBalanceUpdate(update, BalanceUsage.current(update, null), tally.result(), cards,
                Locale.GERMAN);
        assertEquals("Siegquote bei den Topspielern: 40,0 % in den 7 Tagen davor → 61,0 % in den 3 Tagen danach"
                + " (+21,0 Punkte)", de.groups().getFirst().cards().getFirst().winRate());

        assertFalse(mapper.toBalanceUpdate(update, BalanceUsage.current(update, null), BalanceWinRates.NONE, cards,
                Locale.JAPANESE).showWinRateNotice());
    }

    @Test
    void カードのステータスの秒と言葉と小数点は表示言語に合わせる() {
        // 秒と言葉はゲームの表記を messages に写してあるので、本番と同じ ICU のメッセージソースで組み立てる。
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));

        assertEquals("1.8秒", mapper.statValue("{s:1.8}", Locale.JAPANESE));
        assertEquals("1.8sec", mapper.statValue("{s:1.8}", Locale.ENGLISH));
        assertEquals("1,8s", mapper.statValue("{s:1.8}", Locale.GERMAN));
        assertEquals("4秒-22秒", mapper.statValue("{s:4}-{s:22}", Locale.JAPANESE));
        assertEquals("1.1秒 x2", mapper.statValue("{s:1.1} x2", Locale.JAPANESE));
        // ゲームの表記どおり全角の「／」
        assertEquals("空中／地上", mapper.statValue("{t:stat.TID_TARGETS_AIR_AND_GROUND}", Locale.JAPANESE));
        assertEquals("Air & Ground", mapper.statValue("{t:stat.TID_TARGETS_AIR_AND_GROUND}", Locale.ENGLISH));
        assertEquals("6,5", mapper.statValue("6.5", Locale.GERMAN));
        assertEquals("3,5-6", mapper.statValue("3.5-6", Locale.FRENCH));
        // ゲームの画面どおり、大きな数に桁区切りは入れない
        assertEquals("5743", mapper.statValue("5743", Locale.GERMAN));
        assertEquals("102-490", mapper.statValue("102-490", Locale.ENGLISH));
        assertNull(mapper.statValue(null, Locale.JAPANESE));
    }

    @Test
    void カードのステータスは通常_スキル_限界突破_ヒーローの順に分け載っていないカードは欄ごと出さない() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<CardStats.Row> rows = List.of(
                new CardStats.Row(CardStats.Form.HERO, "stat.TID_SPELL_ATTRIBUTE_DAMAGE_PER_SECOND", "408 x2", null, null),
                new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH", "1153", "721", null),
                new CardStats.Row(CardStats.Form.HERO, "=砲台のヒットポイント", "2454", "1536", "ja"),
                new CardStats.Row(CardStats.Form.EVOLUTION, "stat.TID_SNIPER_AMMO", "3", "3", null));

        CardStatsView view = mapper.toCardStats(stats("Musketeer", rows), "Musketeer", Locale.JAPANESE);

        assertEquals(3, view.sections().size());
        assertNull(view.sections().get(0).heading());
        assertEquals(new CardStatsView.Row("ヒットポイント", "1153", "721"), view.sections().get(0).rows().get(0));
        assertEquals("限界突破", view.sections().get(1).heading());
        assertEquals("スキル(ヒーロー)", view.sections().get(2).heading());
        assertNull(view.sections().get(2).rows().get(0).level11());
        // 公式の訳が無い項目は日本語の画面にだけ、日本語の画面の表記のまま出す
        assertEquals(new CardStatsView.Row("砲台のヒットポイント", "2454", "1536"), view.sections().get(2).rows().get(1));
        assertEquals(1, mapper.toCardStats(stats("Musketeer", rows), "Musketeer", Locale.ENGLISH)
                .sections().get(2).rows().size());
        assertTrue(view.notice().startsWith("2026年10月25日時点のゲーム内の値"), view.notice());
        assertTrue(view.notice().contains("レベル11(チャレンジレベル)"), view.notice());
        assertNull(mapper.toCardStats(stats("Musketeer", rows), "Tower Princess", Locale.JAPANESE));
    }

    @Test
    void 後から1枚だけレベル11で読み取ったカードは注記にその日とレベル16を計算したことを出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        CardStats stats = new CardStats(LocalDate.of(2026, 10, 25), Map.of(
                "Barbarian King", List.of(new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH",
                        "5623", "3520", null)),
                "Knight", List.of(new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH",
                        "2822", "1766", null))),
                Map.of("Barbarian King", new CardStats.Reading(LocalDate.of(2026, 12, 8), 11)));

        String king = mapper.toCardStats(stats, "Barbarian King", Locale.JAPANESE).notice();
        String knight = mapper.toCardStats(stats, "Knight", Locale.JAPANESE).notice();

        assertEquals("2026年12月8日時点のゲーム内の値です。レベル16の値は、レベル11(チャレンジレベル)の値から倍率で計算しました。",
                king);
        assertTrue(knight.startsWith("2026年10月25日時点のゲーム内の値"), knight);
        assertTrue(knight.contains("レベル11(チャレンジレベル)の値は倍率から計算"), knight);
    }

    @Test
    void ヒーローとチャンピオンのスキルの欄はスキル名を見出しにして先頭に発動のエリクサーを出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        CardStats stats = new CardStats(LocalDate.of(2026, 10, 25), Map.of(
                "Musketeer", List.of(
                        new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH", "1153", "721", null),
                        new CardStats.Row(CardStats.Form.HERO, "stat.TID_SPELL_ATTRIBUTE_LIFETIME", "{s:10}", "{s:10}",
                                null)),
                "Little Prince", List.of(
                        new CardStats.Row(CardStats.Form.CHAMPION, "stat.TID_SPELL_ATTRIBUTE_HEALTH", "2118", "1325",
                                null))));

        CardStatsView hero = mapper.toCardStats(stats, new CardAbility("Musketeer", false, 3), "Musketeer",
                Locale.JAPANESE);
        CardStatsView champion = mapper.toCardStats(stats, new CardAbility("Little Prince", true, 3), "Little Prince",
                Locale.JAPANESE);

        assertEquals("マスケット砲台(ヒーロー)", hero.sections().get(1).heading());
        assertEquals(new CardStatsView.Row("エリクサーコスト", "3", "3"), hero.sections().get(1).rows().get(0));
        assertEquals(2, hero.sections().get(1).rows().size());
        assertEquals("Trusty Turret (Hero)", mapper.toCardStats(stats, new CardAbility("Musketeer", false, 3),
                "Musketeer", Locale.ENGLISH).sections().get(1).heading());
        assertEquals("ロイヤルレスキュー(スキル)", champion.sections().get(0).heading());
        assertEquals(new CardStatsView.Row("エリクサーコスト", "3", "3"), champion.sections().get(0).rows().get(0));
        // スキルのコストが無いカードは今までどおり
        assertEquals("スキル(ヒーロー)", mapper.toCardStats(stats, "Musketeer", Locale.JAPANESE).sections().get(1).heading());
    }

    @Test
    void 地上の形は別のカードの名前を見出しにして通常の次に並べ地上のエリクサーはステータスに出さない() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        CardStats stats = new CardStats(LocalDate.of(2026, 10, 25), Map.of(
                "Spirit Empress", List.of(
                        new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH", "1791", "1121", null),
                        new CardStats.Row(CardStats.Form.NORMAL, CardStats.GROUND_ELIXIR, "3", "3", null)),
                "Spirit Empress (Ground)", List.of(
                        new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HIT_SPEED", "{s:1.2}", "{s:1.2}",
                                null))));

        CardStatsView view = mapper.toCardStats(stats, "Spirit Empress", Locale.JAPANESE);

        assertEquals(2, view.sections().size());
        assertEquals(List.of(new CardStatsView.Row("ヒットポイント", "1791", "1121")), view.sections().get(0).rows());
        assertEquals("スピリットエンプレス（地上）", view.sections().get(1).heading());
        assertEquals(List.of(new CardStatsView.Row("攻撃速度", "1.2秒", "1.2秒")), view.sections().get(1).rows());
        assertEquals("Spirit Empress (Ground)",
                mapper.toCardStats(stats, "Spirit Empress", Locale.ENGLISH).sections().get(1).heading());
    }

    @Test
    void 地上の形が無いカードでは地上の形の名前を引かない() {
        CardStats stats = stats("Knight",
                List.of(new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_HEALTH", "2822", "1766", null)));

        viewMapper.toCardStats(stats, "Knight", Locale.JAPANESE);

        // 引くと、訳が無いという警告がカードの数だけログに出る
        verify(labels, never()).cardName(eq("Knight (Ground)"), any());
    }

    @Test
    void 地上に出すと別のコストになるカードはカード詳細に地上の形のコストと画像を出す() {
        when(cardImages.groundIcon("Spirit Empress")).thenReturn(icon("/images/cards/spirit-empress-ground.png"));
        CardsResponse.Card empress = new CardsResponse.Card(28000025, "Spirit Empress", 8, 3, 6, "legendary",
                new CardsResponse.Card.IconUrls("empress.png", null, null));
        CardsResponse.Card knight = new CardsResponse.Card(26000000, "Knight", 16, 1, 3, "common",
                new CardsResponse.Card.IconUrls("knight.png", null, null));
        CardStats stats = stats("Spirit Empress",
                List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.GROUND_ELIXIR, "3", "3", null)));

        CardDetailView detail = viewMapper.toCardDetail(empress, stats, Locale.JAPANESE);

        assertEquals(6, detail.elixirCost());
        assertEquals(new CardDetailView.Ground("Spirit Empress (Ground)", "/images/cards/spirit-empress-ground.png", 3),
                detail.ground());
        assertTrue(detail.hasOtherForms());
        assertNull(viewMapper.toCardDetail(knight, stats, Locale.JAPANESE).ground());
    }

    private static CardStats stats() {
        return new CardStats(LocalDate.of(2026, 10, 25), Map.of());
    }

    private static CardStats stats(String card, List<CardStats.Row> rows) {
        return new CardStats(LocalDate.of(2026, 10, 25), Map.of(card, rows));
    }

    @Test
    void タワーへのダメージには減る割合を表示言語の書き方で添えその説明を出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), mock(CardImageService.class));
        List<CardStats.Row> fireball = List.of(
                new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_AREA_DAMAGE", "1100", "688", null),
                new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_TOWER_DAMAGE", "253", null, null));

        CardStatsView ja = mapper.toCardStats(stats("Fireball", fireball), "Fireball", Locale.JAPANESE);
        assertEquals(new CardStatsView.Row("タワーへのダメージ", "253(-77%)", null), ja.sections().get(0).rows().get(1));
        assertEquals("1100", ja.sections().get(0).rows().get(0).level16());
        assertTrue(ja.towerReductionNotice().startsWith("「タワーへのダメージ」の横の%は"), ja.towerReductionNotice());
        // トルコ語は％を数字の前に書く
        assertEquals("253 (-%77)", mapper.toCardStats(stats("Fireball", fireball), "Fireball", Locale.forLanguageTag("tr"))
                .sections().get(0).rows().get(1).level16());

        List<CardStats.Row> knight = List.of(
                new CardStats.Row(CardStats.Form.NORMAL, "stat.TID_SPELL_ATTRIBUTE_DAMAGE", "323", "202", null));
        assertNull(mapper.toCardStats(stats("Knight", knight), "Knight", Locale.JAPANESE).towerReductionNotice());
    }

    private static DeckWinRates.DeckRecord winRateDeck(int wins, int battles, DeckWinRates.TopPlayer top) {
        return new DeckWinRates.DeckRecord(List.of(26000000), List.of(), null, top, battles, wins, 10, 10);
    }

    @Test
    void クイズは通常の姿の画像を使い選択肢を文字にする() {
        CardsResponse.Card knight = new CardsResponse.Card(26000000, "Knight", 16, 1, 3, "common",
                new CardsResponse.Card.IconUrls("knight.png", "knight-evolution.png", "knight-hero.png"));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 10, 26), 1,
                List.of(new QuizQuestion.Elixir(26000000, false, List.of(1, 2, 3, 4), 2)));

        QuizView view = viewMapper.toQuiz(quiz, Map.of(26000000, knight), stats(), Locale.JAPANESE);

        assertEquals("2026-10-26", view.date());
        QuizView.Question question = view.questions().get(0);
        assertEquals("26000000", question.key());
        assertEquals(List.of(new QuizView.Card(26000000, "Knight", "knight.png", null, null)), question.cards());
        assertEquals("elixir", question.type());
        assertEquals("1,2,3,4", question.choicesText());
        assertEquals("2", question.answer());
        assertNull(question.note());
        // 30問に満たない日は、選べる問題数もあるだけにする。
        assertEquals(List.of(), view.sizes());
    }

    @Test
    void クイズのスキルのコストはヒーローならヒーローの姿で出しスキル名を問題文で言う() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        CardsResponse.Card golem = new CardsResponse.Card(26000038, "Ice Golem", 16, 1, 2, "rare",
                new CardsResponse.Card.IconUrls("golem.png", null, "golem-hero.png"));
        CardsResponse.Card prince = new CardsResponse.Card(26000093, "Little Prince", 6, 3, 3, "champion",
                new CardsResponse.Card.IconUrls("prince.png", null, null));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 11, 8), 6, List.of(
                new QuizQuestion.AbilityCost(26000038, false, List.of(1, 2, 3, 4), 1),
                new QuizQuestion.AbilityCost(26000093, true, List.of(2, 3, 4, 5), 1)));

        QuizView view = mapper.toQuiz(quiz, Map.of(26000038, golem, 26000093, prince), stats(), Locale.JAPANESE);

        QuizView.Question hero = view.questions().get(0);
        assertEquals("ability:26000038", hero.key());
        assertEquals("ability", hero.type());
        assertEquals("スキル「猛吹雪」の発動に必要なエリクサーは?", hero.prompt());
        assertEquals(List.of(new QuizView.Card(26000038, "アイスゴーレム", "golem-hero.png", null, "猛吹雪")), hero.cards());
        assertEquals("1,2,3,4", hero.choicesText());
        assertEquals("1", hero.answer());
        QuizView.Question champion = view.questions().get(1);
        assertEquals("prince.png", champion.cards().get(0).iconUrl());
        assertEquals("スキル「ロイヤルレスキュー」の発動に必要なエリクサーは?", champion.prompt());
        assertEquals(List.of("ヒーローとチャンピオンのスキルのエリクサーを当てよう"), view.leads());
    }

    @Test
    void クイズの地上の形は地上の画像と名前で出しどちらの形かを問題文で言いもう一方のコストを添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        when(cardImages.groundIcon("Spirit Empress")).thenReturn(icon("/images/cards/spirit-empress-ground.png"));
        CardsResponse.Card empress = new CardsResponse.Card(28000025, "Spirit Empress", 8, 3, 6, "legendary",
                new CardsResponse.Card.IconUrls("empress.png", null, null));
        CardsResponse.Card knight = new CardsResponse.Card(26000000, "Knight", 16, 1, 3, "common",
                new CardsResponse.Card.IconUrls("knight.png", null, null));
        CardStats stats = stats("Spirit Empress",
                List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.GROUND_ELIXIR, "3", "3", null)));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 10, 26), 1, List.of(
                new QuizQuestion.Elixir(28000025, true, List.of(2, 3, 4, 5), 1),
                new QuizQuestion.Elixir(28000025, false, List.of(3, 4, 5, 6), 3),
                new QuizQuestion.Elixir(26000000, false, List.of(1, 2, 3, 4), 2)));

        List<QuizView.Question> questions = mapper.toQuiz(quiz, Map.of(28000025, empress, 26000000, knight), stats,
                Locale.JAPANESE).questions();

        QuizView.Question ground = questions.get(0);
        assertEquals("28000025g", ground.key());
        assertEquals("スピリットエンプレス（地上）", ground.cards().get(0).name());
        assertEquals("/images/cards/spirit-empress-ground.png", ground.cards().get(0).iconUrl());
        assertEquals("地上に出すときのエリクサーは?", ground.prompt());
        assertEquals("霊龍にまたがって出すと6エリクサーです", ground.note());
        QuizView.Question mounted = questions.get(1);
        assertEquals("28000025", mounted.key());
        assertEquals("スピリットエンプレス", mounted.cards().get(0).name());
        assertEquals("empress.png", mounted.cards().get(0).iconUrl());
        assertEquals("霊龍にまたがって出すときのエリクサーは?", mounted.prompt());
        assertEquals("地上に出すと3エリクサーです", mounted.note());
        QuizView.Question other = questions.get(2);
        assertEquals("このカードのエリクサーは?", other.prompt());
        assertNull(other.note());
    }

    @Test
    void クイズの並べ替えは最初に見せる並びのカードとヒットポイントと正しい並びを出し問題の種類の説明を種類の順に並べる() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        Map<Integer, CardsResponse.Card> cards = Map.of(
                26000000, new CardsResponse.Card(26000000, "Knight", 16, 1, 3, "common",
                        new CardsResponse.Card.IconUrls("knight.png", null, null)),
                26000003, new CardsResponse.Card(26000003, "Giant", 16, 1, 5, "rare",
                        new CardsResponse.Card.IconUrls("giant.png", null, null)),
                26000014, new CardsResponse.Card(26000014, "Musketeer", 16, 1, 4, "rare",
                        new CardsResponse.Card.IconUrls("musketeer.png", null, null)),
                26000021, new CardsResponse.Card(26000021, "Hog Rider", 16, 1, 4, "rare",
                        new CardsResponse.Card.IconUrls("hog.png", null, null)));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 10, 31), 5, List.of(
                new QuizQuestion.HpOrder(List.of(new QuizQuestion.HpCard(26000014, null, 1153),
                        new QuizQuestion.HpCard(26000003, null, 6339), new QuizQuestion.HpCard(26000000, null, 2822),
                        new QuizQuestion.HpCard(26000021, null, 2711))),
                new QuizQuestion.Elixir(26000000, false, List.of(1, 2, 3, 4), 2)));

        QuizView view = mapper.toQuiz(quiz, cards, stats(), Locale.JAPANESE);

        // 並べ替えが先に出る日でも、説明はエリクサー → 並べ替えの順
        assertEquals(List.of("カードのエリクサーコストを当てよう", "ヒットポイントの多い順に並べよう"), view.leads());
        QuizView.Question question = view.questions().get(0);
        assertEquals("hp", question.type());
        assertEquals("hp:26000014-26000003-26000000-26000021", question.key());
        assertEquals("ヒットポイントが多い順に並べよう", question.prompt());
        assertEquals("ヒットポイントはレベル16の値です", question.note());
        assertEquals(List.of(new QuizView.Card(26000014, "マスケット銃士", "musketeer.png", "1153", null),
                new QuizView.Card(26000003, "ジャイアント", "giant.png", "6339", null),
                new QuizView.Card(26000000, "ナイト", "knight.png", "2822", null),
                new QuizView.Card(26000021, "ホグライダー", "hog.png", "2711", null)), question.cards());
        assertEquals("1230", question.answer());
        assertEquals("", question.choicesText());
    }

    @Test
    void クイズの並べ替えはどの姿のヒットポイントかの注釈を添える() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        Map<Integer, CardsResponse.Card> cards = Map.of(
                1, new CardsResponse.Card(1, "Suspicious Bush", 16, null, 2, "rare", null),
                2, new CardsResponse.Card(2, "Barbarians", 16, null, 5, "common", null),
                3, new CardsResponse.Card(3, "Dark Prince", 16, null, 4, "epic", null),
                4, new CardsResponse.Card(4, "Guards", 16, null, 3, "epic", null),
                5, new CardsResponse.Card(5, "Knight", 16, null, 3, "common", null));
        CardStats stats = new CardStats(LocalDate.of(2026, 10, 25), Map.of(
                "Barbarians", List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.COUNT, "5", "5", null)),
                "Dark Prince", List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.SHIELD_HEALTH, "384", "240", null)),
                "Guards", List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.COUNT, "3", "3", null),
                        new CardStats.Row(CardStats.Form.NORMAL, CardStats.SHIELD_HEALTH, "409", "256", null))));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 10, 31), 5, List.of(
                new QuizQuestion.HpOrder(List.of(new QuizQuestion.HpCard(1, null, 130), new QuizQuestion.HpCard(2, null, 1145),
                        new QuizQuestion.HpCard(3, null, 1918), new QuizQuestion.HpCard(4, null, 130))),
                new QuizQuestion.HpOrder(List.of(new QuizQuestion.HpCard(5, null, 2822), new QuizQuestion.HpCard(2, null, 1145),
                        new QuizQuestion.HpCard(3, null, 1918), new QuizQuestion.HpCard(1, null, 130)))));

        List<QuizView.Card> shown = mapper.toQuiz(quiz, cards, stats, Locale.JAPANESE).questions().get(0).cards();

        // 別のユニットが出るカードはカードごとの文言、何体も出る・シールドがあるだけのカードはステータスの行から
        assertEquals("草のヒットポイント", shown.get(0).condition());
        assertEquals("1体あたり", shown.get(1).condition());
        assertEquals("シールドを除く", shown.get(2).condition());
        assertEquals("1体あたり・シールドを除く", shown.get(3).condition());
        assertNull(mapper.toQuiz(quiz, cards, stats, Locale.JAPANESE).questions().get(1).cards().get(0).condition());
    }

    @Test
    void クイズの並べ替えでカードとは別のユニットはカードの名前と画像で出しどのユニットかを注釈で言う() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        Map<Integer, CardsResponse.Card> cards = Map.of(
                1, new CardsResponse.Card(1, "Goblinstein", 6, null, 5, "champion",
                        new CardsResponse.Card.IconUrls("goblinstein.png", null, null)),
                2, new CardsResponse.Card(2, "Knight", 16, null, 3, "common", null));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 10, 31), 5, List.of(
                new QuizQuestion.HpOrder(List.of(new QuizQuestion.HpCard(1, "monster", 3578),
                        new QuizQuestion.HpCard(2, null, 2822), new QuizQuestion.HpCard(1, null, 1153),
                        new QuizQuestion.HpCard(2, null, 130)))));

        QuizView.Question question = mapper.toQuiz(quiz, cards, stats(), Locale.JAPANESE).questions().get(0);

        assertEquals("hp:1.monster-2-1-2", question.key());
        assertEquals(new QuizView.Card(1, "ゴブリンシュタイン", "goblinstein.png", "3578", "モンスターのヒットポイント"),
                question.cards().get(0));
        assertEquals(new QuizView.Card(1, "ゴブリンシュタイン", "goblinstein.png", "1153", "博士のヒットポイント"),
                question.cards().get(2));
    }

    @Test
    void クイズの呪文の問題は呪文を主役にして候補と倒せる位置とダメージを出す() {
        ViewMapper mapper = new ViewMapper(new LabelResolver(IcuMessageSource.forBasename("messages")),
                mock(CountryNames.class), mock(TimeFormatter.class), cardImages);
        Map<Integer, CardsResponse.Card> cards = Map.of(
                28000000, new CardsResponse.Card(28000000, "Fireball", 16, null, 4, "rare",
                        new CardsResponse.Card.IconUrls("fireball.png", null, null)),
                28000014, new CardsResponse.Card(28000014, "Earthquake", 16, null, 3, "rare", null),
                26000014, new CardsResponse.Card(26000014, "Musketeer", 16, null, 4, "rare", null),
                26000038, new CardsResponse.Card(26000038, "Ice Wizard", 16, null, 3, "legendary", null),
                26000013, new CardsResponse.Card(26000013, "Barbarians", 16, null, 5, "common", null),
                27000000, new CardsResponse.Card(27000000, "Cannon", 16, null, 3, "common", null));
        CardStats stats = new CardStats(LocalDate.of(2026, 10, 25), Map.of("Barbarians",
                List.of(new CardStats.Row(CardStats.Form.NORMAL, CardStats.COUNT, "5", "5", null))));
        DailyQuiz quiz = new DailyQuiz(LocalDate.of(2026, 11, 1), 6, List.of(
                new QuizQuestion.SpellKill(28000000, List.of(new QuizQuestion.HpCard(26000014, null, 1153),
                        new QuizQuestion.HpCard(26000038, null, 1100), new QuizQuestion.HpCard(26000013, null, 1145),
                        new QuizQuestion.HpCard(27000000, null, 1316)), List.of(1100, 1100, 1100, 1100)),
                new QuizQuestion.SpellKill(28000014, List.of(new QuizQuestion.HpCard(26000014, null, 1153),
                        new QuizQuestion.HpCard(26000038, null, 1100), new QuizQuestion.HpCard(26000013, null, 1145),
                        new QuizQuestion.HpCard(27000000, null, 1316)), List.of(390, 390, 390, 1365))));

        QuizView view = mapper.toQuiz(quiz, cards, stats, Locale.JAPANESE);

        assertEquals(List.of("呪文1発で倒せるカードを選ぼう"), view.leads());
        QuizView.Question fireball = view.questions().get(0);
        assertEquals("spell", fireball.type());
        assertEquals("spell:28000000:26000014-26000038-26000013-27000000", fireball.key());
        assertEquals("同じレベルのとき、ファイアボール1発で倒せるのはどれ?(当てはまるものをすべて選ぶ)", fireball.prompt());
        assertEquals(new QuizView.Card(28000000, "ファイアボール", "fireball.png", "1100", null), fireball.subject());
        assertEquals("1", fireball.answer());
        assertEquals("1体あたり", fireball.cards().get(2).condition());
        assertEquals("ダメージは1100です(ダメージもヒットポイントもレベル16の値)", fireball.note());
        // 時間で削る呪文は効果時間いっぱい当てたときで聞き、建物へのダメージが違えば添える
        QuizView.Question earthquake = view.questions().get(1);
        assertEquals("同じレベルのとき、アースクエイクを効果時間いっぱい当てて倒せるのはどれ?(当てはまるものをすべて選ぶ)",
                earthquake.prompt());
        assertEquals("3", earthquake.answer());
        assertEquals("ダメージは390、建物には1365です(ダメージもヒットポイントもレベル16の値)", earthquake.note());
    }
}
