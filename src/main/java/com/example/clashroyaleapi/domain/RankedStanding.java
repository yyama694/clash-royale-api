package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.PlayerResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * 今シーズンのランク戦の成績のうち、画面に出してよいもの。
 *
 * @param league 今の7段階のリーグ({@link RankedLeague})
 * @param rank   世界の順位。順位の無い人は null
 * @param rating レーティング。付くのは一番上のリーグだけで、無ければ null
 */
public record RankedStanding(int league, Integer rank, Integer rating) {

    /** 成績の低い順。レーティングが同じなら、順位の数字が小さいほうを高いとする。 */
    public static final Comparator<RankedStanding> BY_STRENGTH = Comparator.comparingInt(RankedStanding::league)
            .thenComparing(RankedStanding::rating, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(RankedStanding::rank, Comparator.nullsFirst(Comparator.reverseOrder()));

    /** 出せる成績の無い人(ランク戦に入れない人など)は空。 */
    public static Optional<RankedStanding> of(PlayerResponse player, Instant now) {
        PlayerResponse.RankedSeasonResult ranked = player.currentPathOfLegendSeasonResult();
        if (ranked == null) {
            return Optional.empty();
        }
        if (ranked.hasRank()) {
            return Optional.of(new RankedStanding(RankedLeague.TOP, ranked.rank(), ranked.trophies()));
        }
        OptionalInt league = RankedLeague.currentOf(ranked.leagueNumber(), player.trophies(), now);
        if (league.isEmpty()) {
            return Optional.empty();
        }
        Integer rating = league.getAsInt() == RankedLeague.TOP && ranked.trophies() != null && ranked.trophies() > 0
                ? ranked.trophies() : null;
        return Optional.of(new RankedStanding(league.getAsInt(), null, rating));
    }
}
