package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.PlayerResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * 2人のプレイヤーの見比べ。項目ごとに、どちらが上かを決める。
 * 画面に出す値で比べ、同じ値なら差を付けない(細かい値で比べると、両方に「勝率63%」と出ているのに片方だけが上に見える)。
 */
public record PlayerComparison(Side left, Side right) {

    public enum Better {
        LEFT, RIGHT, NEITHER;

        private static Better of(int comparison) {
            return comparison > 0 ? LEFT : comparison < 0 ? RIGHT : NEITHER;
        }
    }

    /**
     * @param ranked 今シーズンのランク戦の成績。出せる成績が無ければ null
     * @param recent 直近の対戦の集計。対戦履歴を取れなかったときは null
     * @param daily  「今日の対戦」を数える材料。対戦履歴を取れなかったときと、本人が戦った対戦が履歴に無いときは null
     */
    public record Side(PlayerResponse player, RankedStanding ranked, PlayerBattleStats recent, DailyBattles daily) {

        /** @param battleLog 取れなかったときは null */
        public static Side of(PlayerResponse player, List<BattleLogEntry> battleLog, Instant now) {
            return new Side(player, RankedStanding.of(player, now).orElse(null),
                    battleLog == null ? null : PlayerBattleStats.from(battleLog),
                    battleLog == null ? null : DailyBattles.from(battleLog, player.tag()).orElse(null));
        }

        /** 通算の勝率(%、小数1桁)。勝ちも負けも無い人は空。 */
        public OptionalDouble lifetimeWinRate() {
            int battles = player.wins() + player.losses();
            return battles == 0 ? OptionalDouble.empty()
                    : OptionalDouble.of(Math.round(1000.0 * player.wins() / battles) / 10.0);
        }

        /** ランク戦の過去のシーズンで一番良かった世界の順位。無ければ null。 */
        public Integer bestRank() {
            PlayerResponse.RankedSeasonResult best = player.bestPathOfLegendSeasonResult();
            return best != null && best.hasRank() ? best.rank() : null;
        }
    }

    public Better trophies() {
        return Better.of(Integer.compare(left.player().trophies(), right.player().trophies()));
    }

    /** 成績を出せない人は、出せる人より下とする。 */
    public Better ranked() {
        return Better.of(Comparator.nullsFirst(RankedStanding.BY_STRENGTH).compare(left.ranked(), right.ranked()));
    }

    public Better recentWinRate() {
        if (left.recent() == null || right.recent() == null
                || left.recent().total() == 0 || right.recent().total() == 0) {
            return Better.NEITHER;
        }
        return Better.of(Integer.compare(left.recent().winRatePercent(), right.recent().winRatePercent()));
    }

    public Better lifetimeWinRate() {
        OptionalDouble leftRate = left.lifetimeWinRate();
        OptionalDouble rightRate = right.lifetimeWinRate();
        if (leftRate.isEmpty() || rightRate.isEmpty()) {
            return Better.NEITHER;
        }
        return Better.of(Double.compare(leftRate.getAsDouble(), rightRate.getAsDouble()));
    }

    public Better threeCrownWins() {
        return Better.of(Integer.compare(left.player().threeCrownWins(), right.player().threeCrownWins()));
    }

    /** 順位の無い人は、ある人より下とする。 */
    public Better bestRank() {
        return Better.of(Comparator.nullsFirst(Comparator.<Integer>reverseOrder())
                .compare(left.bestRank(), right.bestRank()));
    }
}
