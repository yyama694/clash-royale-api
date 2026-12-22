package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.Tags;

import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 終わったシーズンの最終順位(世界の上位1000人)から引く、プレイヤーごとの過去最高の最終順位。
 * 同じ順位が複数のシーズンにあれば、新しいシーズンを採る。作った後は変えず、シーズンを足すときは新しく作る
 * (画面のリクエストが読み、裏のスレッドが差し替えるため)。
 */
public final class FinalRankIndex {

    public static final FinalRankIndex EMPTY = new FinalRankIndex(Set.of(), Map.of());

    public record Standing(String tag, int rank) {
    }

    public record Best(int rank, YearMonth season) {
    }

    private final Set<YearMonth> seasons;
    private final Map<String, Best> byTag;

    private FinalRankIndex(Set<YearMonth> seasons, Map<String, Best> byTag) {
        this.seasons = seasons;
        this.byTag = byTag;
    }

    /** このシーズンを足した索引。足したシーズンは、最終順位が空でも「取り込み済み」とする。 */
    public FinalRankIndex with(Map<YearMonth, List<Standing>> standingsBySeason) {
        Map<String, Best> next = new HashMap<>(byTag);
        standingsBySeason.forEach((season, standings) -> {
            for (Standing standing : standings) {
                next.merge(Tags.normalize(standing.tag()), new Best(standing.rank(), season), FinalRankIndex::better);
            }
        });
        Set<YearMonth> nextSeasons = new HashSet<>(seasons);
        nextSeasons.addAll(standingsBySeason.keySet());
        return new FinalRankIndex(Set.copyOf(nextSeasons), Map.copyOf(next));
    }

    public boolean contains(YearMonth season) {
        return seasons.contains(season);
    }

    public Collection<YearMonth> seasons() {
        return seasons;
    }

    public Optional<Best> best(String tag) {
        return Optional.ofNullable(byTag.get(Tags.normalize(tag)));
    }

    public int players() {
        return byTag.size();
    }

    private static Best better(Best a, Best b) {
        if (a.rank() != b.rank()) {
            return a.rank() < b.rank() ? a : b;
        }
        return a.season().isAfter(b.season()) ? a : b;
    }
}
