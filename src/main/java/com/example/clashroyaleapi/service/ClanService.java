package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.dto.ClanSearchResponse;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.domain.ClanSearchResult;
import com.example.clashroyaleapi.domain.ClanWarHistory;
import com.example.clashroyaleapi.domain.ClanWarParticipation;
import com.example.clashroyaleapi.domain.LastWarParticipation;
import com.example.clashroyaleapi.domain.MemberSortKey;
import com.example.clashroyaleapi.domain.PlayerSighting;
import com.example.clashroyaleapi.domain.SortDirection;
import com.example.clashroyaleapi.store.PlayerNameIndex;
import com.example.clashroyaleapi.store.PlayerSightingLog;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class ClanService {

    // 名前検索の1ページの件数。公式APIは多いと320件ほど返すため、ページ送りにする。
    public static final int SEARCH_PAGE_SIZE = 20;
    // 公式APIはnameが3文字未満だと400エラーになる。
    private static final int MIN_SEARCH_NAME_LENGTH = 3;

    private final ClashRoyaleApiClient apiClient;
    private final PlayerSightingLog sightingLog;

    public ClanService(ClashRoyaleApiClient apiClient, PlayerSightingLog sightingLog) {
        this.apiClient = apiClient;
        this.sightingLog = sightingLog;
    }

    public ClanResponse findClan(String tag) {
        return recordMembers(apiClient.getClan(tag));
    }

    /** クラン対戦に参加していないクランは空。それ以外の取得失敗は例外のまま投げる。 */
    public Optional<ClanWarParticipation> findWarParticipation(ClanResponse clan) {
        try {
            return Optional.of(ClanWarParticipation.of(clan.memberList(), apiClient.getCurrentRiverRace(clan.tag())));
        } catch (ResourceNotFoundException e) {
            return Optional.empty();
        }
    }

    /** クラン対戦に参加したことのないクランは週が空になる。それ以外の取得失敗は例外のまま投げる。 */
    public ClanWarHistory findWarHistory(ClanResponse clan) {
        try {
            return ClanWarHistory.of(clan.tag(), apiClient.getRiverRaceHistory(clan.tag()));
        } catch (ResourceNotFoundException e) {
            return new ClanWarHistory(List.of());
        }
    }

    /**
     * 先週のクラン対戦の参加状況。先週対戦していないクランは空。それ以外の取得失敗は例外のまま投げる。
     * クラン対戦成績(findWarHistory)と同じ応答(キャッシュ)から作るので、公式APIの呼び出しは増えない。
     */
    public Optional<LastWarParticipation> findLastWarParticipation(ClanResponse clan) {
        try {
            return LastWarParticipation.of(clan.tag(), clan.memberList(), apiClient.getRiverRaceHistory(clan.tag()),
                    Instant.now());
        } catch (ResourceNotFoundException e) {
            return Optional.empty();
        }
    }

    /**
     * クランタグ・クラン名のどちらでも検索できるようにする。
     * タグとして成立する形式ならまずタグ検索を試み、空振りしたらクラン名の部分一致検索にフォールバックする。
     * page はクラン名の候補のページ番号(1始まり)。範囲外なら最初か最後のページにする。
     */
    public ClanSearchResult search(String query, int page) {
        if (query == null || query.isBlank()) {
            return new ClanSearchResult.NotFound("");
        }
        String trimmed = query.strip();
        // クランの招待リンクと全角で打ったタグもタグとして読む。クラン名として探すときは入力のまま使う。
        String tagInput = Tags.clanTagInput(trimmed);
        if (Tags.looksLikeTag(tagInput)) {
            Optional<ClanResponse> clan = findClanOrEmpty(tagInput);
            if (clan.isPresent()) {
                return new ClanSearchResult.Found(clan.get());
            }
        }
        return searchByName(trimmed, page);
    }

    public List<ClanResponse.Member> sortMembers(List<ClanResponse.Member> members, MemberSortKey sortKey,
            SortDirection direction) {
        if (members == null) {
            return List.of();
        }
        // ソート指定が無い場合は公式APIが返す元の並び順(ゲーム内のクランの順位)をそのまま使う。
        if (sortKey == null) {
            return members;
        }
        Comparator<ClanResponse.Member> comparator = sortKey.comparator(direction);
        return members.stream().sorted(comparator).toList();
    }

    private Optional<ClanResponse> findClanOrEmpty(String tag) {
        try {
            return Optional.ofNullable(apiClient.getClan(tag)).map(this::recordMembers);
        } catch (ResourceNotFoundException e) {
            return Optional.empty();
        }
    }

    private ClanResponse recordMembers(ClanResponse clan) {
        if (clan != null && clan.memberList() != null) {
            sightingLog.record(clan.memberList().stream()
                    .map(member -> new PlayerSighting(member.tag(), member.name()))
                    .toList());
        }
        return clan;
    }

    private ClanSearchResult searchByName(String name, int page) {
        List<ClanSearchResponse.ClanSummary> results = apiClient.searchClansByName(padToMinimumLength(name));
        if (results.isEmpty()) {
            return new ClanSearchResult.NotFound(name);
        }
        int lastPage = (results.size() - 1) / SEARCH_PAGE_SIZE + 1;
        int offset = (Math.clamp(page, 1, lastPage) - 1) * SEARCH_PAGE_SIZE;
        List<ClanSearchResponse.ClanSummary> shown = results.stream()
                .sorted(closestNameFirst(name))
                .skip(offset)
                .limit(SEARCH_PAGE_SIZE)
                .toList();
        return new ClanSearchResult.Candidates(shown, results.size(), offset);
    }

    /**
     * 名前が同じクラン、打った文字がそのまま入っているクラン、残りの順。それぞれの中はクランスコアの高い順。
     * 公式APIは空白で区切った語のどれかが入ったクランも返す(「MEXICO SIGESA」で「NOVA MEXICO」など)。スコア順だけだと、
     * 名前を正確に打っても強い別のクランに押し出されて見つからなかった(2026-12-23、22クラン中10クラン)。
     */
    private static Comparator<ClanSearchResponse.ClanSummary> closestNameFirst(String name) {
        String key = PlayerNameIndex.normalize(name);
        return Comparator.<ClanSearchResponse.ClanSummary>comparingInt(clan -> {
            String clanName = PlayerNameIndex.normalize(clan.name());
            return clanName.equals(key) ? 0 : clanName.contains(key) ? 1 : 2;
        }).thenComparing(Comparator.comparingInt(ClanSearchResponse.ClanSummary::clanScore).reversed());
    }

    /**
     * 「償い」のような2文字のクラン名でも検索できるよう、部分一致検索の性質を利用して
     * 末尾に全角スペースを補い最低文字数を満たす。
     * 絵文字入りのクラン名でも正しく数えるため、String#length()(UTF-16単位)ではなくコードポイント数で判定する。
     */
    private String padToMinimumLength(String name) {
        int length = name.codePointCount(0, name.length());
        if (length >= MIN_SEARCH_NAME_LENGTH) {
            return name;
        }
        return name + "　".repeat(MIN_SEARCH_NAME_LENGTH - length);
    }
}
