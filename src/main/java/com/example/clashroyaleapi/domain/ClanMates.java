package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.ClanResponse;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * クランの中での本人の順位と、順位の近い仲間(本人は含まない。順位の順)。
 * 順位はゲーム内のクランの順位(clanRank)で、クラン情報画面のメンバー一覧と同じ。
 */
public record ClanMates(int rank, int total, List<ClanResponse.Member> nearest) {

    private static final int MAX_NEAREST = 4;

    /** 本人がメンバーにいない(抜けた直後で、プレイヤーとクランの応答が食い違うなど)か、順位が返らなければ空。 */
    public static Optional<ClanMates> of(List<ClanResponse.Member> members, String playerTag) {
        if (members == null) {
            return Optional.empty();
        }
        String tag = Tags.normalize(playerTag);
        List<ClanResponse.Member> ranked = members.stream()
                .filter(member -> member.tag() != null && member.clanRank() > 0)
                .sorted(Comparator.comparingInt(ClanResponse.Member::clanRank))
                .toList();
        return IntStream.range(0, ranked.size())
                .filter(i -> Tags.normalize(ranked.get(i).tag()).equals(tag))
                .boxed()
                .findFirst()
                .map(self -> around(ranked, self, members.size()));
    }

    /** 前後2人ずつ。クランの一番上や一番下の人では、足りない分を反対側から補う。 */
    private static ClanMates around(List<ClanResponse.Member> ranked, int self, int total) {
        int from = Math.clamp(self - MAX_NEAREST / 2, 0, Math.max(0, ranked.size() - 1 - MAX_NEAREST));
        int to = Math.min(ranked.size(), from + MAX_NEAREST + 1);
        List<ClanResponse.Member> nearest = IntStream.range(from, to)
                .filter(i -> i != self)
                .mapToObj(ranked::get)
                .toList();
        return new ClanMates(ranked.get(self).clanRank(), total, nearest);
    }
}
