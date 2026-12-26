package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.ClanSearchResponse;
import com.example.clashroyaleapi.client.dto.CurrentRiverRaceResponse;
import com.example.clashroyaleapi.client.dto.RiverRaceLogResponse;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.domain.ClanSearchResult;
import com.example.clashroyaleapi.domain.ClanWarHistory;
import com.example.clashroyaleapi.domain.ClanWarParticipation;
import com.example.clashroyaleapi.domain.LastWarParticipation;
import com.example.clashroyaleapi.domain.MemberSortKey;
import com.example.clashroyaleapi.domain.SortDirection;
import com.example.clashroyaleapi.store.PlayerSightingLog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Controllerから切り出したことで、Springコンテキストを起動せずに
 * タグ検索とクラン名検索の振り分けロジックを検証できるようになっている。
 */
class ClanServiceTest {

    private ClashRoyaleApiClient apiClient;
    private ClanService clanService;

    @BeforeEach
    void setUp() {
        apiClient = mock(ClashRoyaleApiClient.class);
        clanService = new ClanService(apiClient, mock(PlayerSightingLog.class));
    }

    @Test
    void タグとして一致すればクランを返す() {
        ClanResponse clan = clan("#2XYZ456", "Royals");
        when(apiClient.getClan("2XYZ456")).thenReturn(clan);

        ClanSearchResult result = clanService.search("2XYZ456", 1);

        ClanSearchResult.Found found = assertInstanceOf(ClanSearchResult.Found.class, result);
        assertEquals("Royals", found.clan().name());
    }

    @Test
    void 全角で打ったタグと招待リンクもタグとして探す() {
        ClanResponse clan = clan("#2XYZ456", "Royals");
        when(apiClient.getClan("#2XYZ456")).thenReturn(clan);

        assertInstanceOf(ClanSearchResult.Found.class, clanService.search("＃２ＸＹＺ４５６", 1));
        assertInstanceOf(ClanSearchResult.Found.class,
                clanService.search("https://link.clashroyale.com/invite/clan/ja?tag=2XYZ456&token=abc&platform=iOS", 1));
        verify(apiClient, never()).searchClansByName(anyString());
    }

    @Test
    void タグとして見つからなければクラン名検索にフォールバックする() {
        when(apiClient.getClan(anyString())).thenThrow(new ResourceNotFoundException("not found", null));
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of(summary("#A", "ABCDEF", 100, 10)));

        ClanSearchResult result = clanService.search("ABCDEF", 1);

        assertInstanceOf(ClanSearchResult.Candidates.class, result);
    }

    @Test
    void 日本語のクラン名ではタグ検索を試みずに名前検索へ直行する() {
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of(summary("#A", "償い", 100, 10)));

        clanService.search("償い", 1);

        verify(apiClient, never()).getClan(anyString());
    }

    @Test
    void 三文字未満のクラン名は全角スペースで補ってから検索する() {
        // 公式APIはnameが3文字未満だと400になるため、部分一致検索の性質を利用して埋める。
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of(summary("#A", "償い", 100, 10)));

        clanService.search("償い", 1);

        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(apiClient).searchClansByName(sent.capture());
        assertEquals("償い　", sent.getValue());
    }

    @Test
    void 絵文字入りのクラン名はコードポイント数で長さを数える() {
        // "A" + 絵文字 は2文字だが String#length() では3になる。length()基準だと補完されず400になってしまう。
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of(summary("#A", "A🔥", 100, 10)));

        clanService.search("A🔥", 1);

        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(apiClient).searchClansByName(sent.capture());
        assertEquals("A🔥　", sent.getValue());
    }

    @Test
    void 名前検索の結果はクランスコア降順で上位のみ返す() {
        List<ClanSearchResponse.ClanSummary> many = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) {
            many.add(summary("#C" + i, "clan" + i, i, 10));
        }
        when(apiClient.searchClansByName(anyString())).thenReturn(many);

        ClanSearchResult result = clanService.search("clan", 1);

        ClanSearchResult.Candidates candidates = assertInstanceOf(ClanSearchResult.Candidates.class, result);
        assertEquals(20, candidates.clans().size());
        assertEquals(30, candidates.total());
        assertEquals(29, candidates.clans().get(0).clanScore());
    }

    @Test
    void 名前が同じクランを先に_次に打った文字がそのまま入ったクランを_それぞれクランスコア順で返す() {
        when(apiClient.searchClansByName("MEXICO SIGESA")).thenReturn(List.of(
                summary("#OTHER", "NOVA MEXICO", 139964, 50),
                summary("#LONGER", "MEXICO SIGESA II", 90000, 30),
                summary("#WEAK", "MEXICO SIGESA", 40000, 10),
                summary("#STRONG", "MEXICO SIGESA", 50000, 20)));

        assertEquals(List.of("#STRONG", "#WEAK", "#LONGER", "#OTHER"), tagsOf(clanService.search("MEXICO SIGESA", 1)));
    }

    @Test
    void 名前が同じかどうかは大文字小文字や装飾タグや全角半角の違いを区別しない() {
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of(
                summary("#OTHER", "Royal Rats", 139964, 50), summary("#SAME", "<c2>Ｔhe  RATS", 100, 10)));

        assertEquals(List.of("#SAME", "#OTHER"), tagsOf(clanService.search("the rats", 1)));
    }

    @Test
    void 二十件より下はページ送りで返し範囲外のページは端のページにする() {
        List<ClanSearchResponse.ClanSummary> many = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) {
            many.add(summary("#C" + i, "clan" + i, i, 10));
        }
        when(apiClient.searchClansByName(anyString())).thenReturn(many);

        ClanSearchResult.Candidates second = assertInstanceOf(ClanSearchResult.Candidates.class,
                clanService.search("clan", 2));
        assertEquals(20, second.offset());
        assertEquals(10, second.clans().size());
        assertEquals(9, second.clans().get(0).clanScore());
        assertEquals(second, clanService.search("clan", 99));
        assertEquals(clanService.search("clan", 1), clanService.search("clan", -5));
    }

    private static List<String> tagsOf(ClanSearchResult result) {
        return assertInstanceOf(ClanSearchResult.Candidates.class, result).clans().stream()
                .map(ClanSearchResponse.ClanSummary::tag).toList();
    }

    @Test
    void どちらでも一致しなければNotFoundを返す() {
        when(apiClient.searchClansByName(anyString())).thenReturn(List.of());

        assertInstanceOf(ClanSearchResult.NotFound.class, clanService.search("存在しないクラン", 1));
    }

    @Test
    void ソート指定がなければAPIの並び順をそのまま返す() {
        List<ClanResponse.Member> members = List.of(member("B", "member", 100), member("A", "leader", 300));

        assertEquals(members, clanService.sortMembers(members, null, SortDirection.ASC));
    }

    @Test
    void 順位の昇順ではトロフィーより順位を優先しゲーム内の順に並ぶ() {
        // ゲーム内の順位はランク戦のレーティングが先なので、トロフィーの少ない人が上に来ることがある。
        List<ClanResponse.Member> members = List.of(ranked("C", 14000, 3), ranked("A", 14000, 1),
                ranked("B", 13155, 2));

        List<ClanResponse.Member> sorted = clanService.sortMembers(members, MemberSortKey.RANK, SortDirection.ASC);

        assertEquals(List.of("A", "B", "C"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 順位を返さなかったメンバーはどちらの向きでも末尾に置く() {
        List<ClanResponse.Member> members = List.of(ranked("unknown", 9000, 0), ranked("A", 9000, 1),
                ranked("B", 8000, 2));

        assertEquals(List.of("A", "B", "unknown"), clanService.sortMembers(members, MemberSortKey.RANK,
                SortDirection.ASC).stream().map(ClanResponse.Member::name).toList());
        assertEquals(List.of("B", "A", "unknown"), clanService.sortMembers(members, MemberSortKey.RANK,
                SortDirection.DESC).stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 役職の昇順ではリーダーが先頭に来る() {
        List<ClanResponse.Member> members =
                List.of(member("B", "member", 100), member("A", "leader", 300), member("C", "elder", 200));

        List<ClanResponse.Member> sorted = clanService.sortMembers(members, MemberSortKey.ROLE, SortDirection.ASC);

        assertEquals(List.of("A", "C", "B"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void トロフィーの降順ソートができる() {
        List<ClanResponse.Member> members = List.of(member("B", "member", 100), member("A", "leader", 300));

        List<ClanResponse.Member> sorted =
                clanService.sortMembers(members, MemberSortKey.TROPHIES, SortDirection.DESC);

        assertEquals(List.of("A", "B"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 最終アクセスの昇順では直近にアクセスしたメンバーが先頭に来る() {
        List<ClanResponse.Member> members = List.of(
                member("old", "member", 100, "20260101T000000.000Z"),
                member("today", "member", 100, "20260915T000000.000Z"),
                member("recent", "member", 100, "20260910T000000.000Z"));

        List<ClanResponse.Member> sorted =
                clanService.sortMembers(members, MemberSortKey.LAST_SEEN, SortDirection.ASC);

        assertEquals(List.of("today", "recent", "old"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 最終アクセスの降順では非アクティブなメンバーが先頭に来る() {
        List<ClanResponse.Member> members = List.of(
                member("today", "member", 100, "20260915T000000.000Z"),
                member("old", "member", 100, "20260101T000000.000Z"));

        List<ClanResponse.Member> sorted =
                clanService.sortMembers(members, MemberSortKey.LAST_SEEN, SortDirection.DESC);

        assertEquals(List.of("old", "today"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 最終アクセスが取得できないメンバーは昇順で末尾に置く() {
        List<ClanResponse.Member> members = List.of(
                member("unknown", "member", 100, null),
                member("today", "member", 100, "20260915T000000.000Z"));

        List<ClanResponse.Member> sorted =
                clanService.sortMembers(members, MemberSortKey.LAST_SEEN, SortDirection.ASC);

        assertEquals(List.of("today", "unknown"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void 最終アクセスが取得できないメンバーは降順でも末尾に置く() {
        List<ClanResponse.Member> members = List.of(
                member("unknown", "member", 100, null),
                member("today", "member", 100, "20260915T000000.000Z"),
                member("old", "member", 100, "20260101T000000.000Z"));

        List<ClanResponse.Member> sorted =
                clanService.sortMembers(members, MemberSortKey.LAST_SEEN, SortDirection.DESC);

        assertEquals(List.of("old", "today", "unknown"), sorted.stream().map(ClanResponse.Member::name).toList());
    }

    @Test
    void ソートキーはURL表記で解決できる() {
        assertEquals(MemberSortKey.LAST_SEEN, MemberSortKey.from("lastSeen").orElseThrow());
        assertEquals(MemberSortKey.TROPHIES, MemberSortKey.from("trophies").orElseThrow());
        assertTrue(MemberSortKey.from("bogus").isEmpty());
    }

    @Test
    void クラン対戦の参加状況はメンバー一覧と突き合わせて返す() {
        ClanResponse clan = new ClanResponse("#2XYZ456", "Royals", "", 100, 0, 1,
                List.of(new ClanResponse.Member("#A", "Alice", "member", 5000, 0, null, 1)), null, 0, 0, null);
        when(apiClient.getCurrentRiverRace("#2XYZ456")).thenReturn(new CurrentRiverRaceResponse("warDay",
                new CurrentRiverRaceResponse.Clan("#2XYZ456",
                        List.of(new CurrentRiverRaceResponse.Participant("#A", "Alice", 6, 2)))));

        ClanWarParticipation war = clanService.findWarParticipation(clan).orElseThrow();

        assertTrue(war.battleDay());
        assertEquals(2, war.members().get(0).decksUsedToday());
    }

    @Test
    void クラン対戦に参加していないクランは空() {
        when(apiClient.getCurrentRiverRace(anyString())).thenThrow(new ResourceNotFoundException("not found", null));

        assertTrue(clanService.findWarParticipation(clan("#2XYZ456", "Royals")).isEmpty());
    }

    @Test
    void クラン対戦成績は公式APIの履歴から自分のクランの週を取り出す() {
        when(apiClient.getRiverRaceHistory("#2XYZ456")).thenReturn(new RiverRaceLogResponse(List.of(
                new RiverRaceLogResponse.RiverRace("20261012T094017.000Z", List.of(
                        new RiverRaceLogResponse.Standing(1, 20,
                                new RiverRaceLogResponse.Clan("#2XYZ456", "Royals", 10000, List.of())))))));

        ClanWarHistory history = clanService.findWarHistory(clan("#2XYZ456", "Royals"));

        assertEquals(1, history.firstPlaceStreak());
    }

    @Test
    void クラン対戦の履歴が見つからないクランは週が空() {
        when(apiClient.getRiverRaceHistory(anyString())).thenThrow(new ResourceNotFoundException("not found", null));

        assertTrue(clanService.findWarHistory(clan("#2XYZ456", "Royals")).weeks().isEmpty());
    }

    @Test
    void 先週の参加状況は公式APIの履歴の一番新しい週から作る() {
        String yesterday = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'.000Z'").withZone(ZoneOffset.UTC)
                .format(Instant.now().minus(Duration.ofDays(1)));
        ClanResponse clan = new ClanResponse("#2XYZ456", "Royals", "", 100, 0, 1,
                List.of(member("Alice", "member", 5000), member("Bob", "member", 4000)), null, 0, 0, null);
        when(apiClient.getRiverRaceHistory("#2XYZ456")).thenReturn(new RiverRaceLogResponse(List.of(
                new RiverRaceLogResponse.RiverRace(yesterday, List.of(
                        new RiverRaceLogResponse.Standing(1, 20, new RiverRaceLogResponse.Clan("#2XYZ456", "Royals", 10000,
                                List.of(new RiverRaceLogResponse.Participant("#Alice", "Alice", 16),
                                        new RiverRaceLogResponse.Participant("#Bob", "Bob", 0)))))))));

        LastWarParticipation war = clanService.findLastWarParticipation(clan).orElseThrow();

        assertEquals(List.of(new LastWarParticipation.Member("#Bob", "Bob", 0),
                new LastWarParticipation.Member("#Alice", "Alice", 16)), war.members());
    }

    @Test
    void クラン対戦の履歴が見つからないクランは先週の参加状況も空() {
        when(apiClient.getRiverRaceHistory(anyString())).thenThrow(new ResourceNotFoundException("not found", null));

        assertTrue(clanService.findLastWarParticipation(clan("#2XYZ456", "Royals")).isEmpty());
    }

    private static ClanResponse clan(String tag, String name) {
        return new ClanResponse(tag, name, "", 100, 0, 1, List.of(), null, 0, 0, null);
    }

    private static ClanSearchResponse.ClanSummary summary(String tag, String name, int score, int members) {
        return new ClanSearchResponse.ClanSummary(tag, name, score, members);
    }

    private static ClanResponse.Member member(String name, String role, int trophies) {
        return member(name, role, trophies, "20260915T000000.000Z");
    }

    private static ClanResponse.Member member(String name, String role, int trophies, String lastSeen) {
        return new ClanResponse.Member("#" + name, name, role, trophies, 0, lastSeen, 0);
    }

    private static ClanResponse.Member ranked(String name, int trophies, int clanRank) {
        return new ClanResponse.Member("#" + name, name, "member", trophies, 0, "20260915T000000.000Z", clanRank);
    }
}
