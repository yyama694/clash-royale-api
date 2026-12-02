package com.example.clashroyaleapi.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * currentDeck のカードは battlelog のカードと同じ形なので、型を共用している。
 * currentWinLoseStreak(連勝・連敗)は、通常のトロフィー戦だけを数えているとみられ実態と合わないので受け取らない
 * (対戦履歴から数える。WinLoseStreak 参照)。
 * expLevel(旧キングレベル)は2026-05-26のXP廃止で更新されなくなり、以後に作られたアカウントは1のままなので受け取らない。
 * 今のゲームが表示するのは kingTowerLevel(カードの強化状況で決まる、最大16)。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerResponse(
        String tag,
        String name,
        int kingTowerLevel,
        int trophies,
        int bestTrophies,
        int wins,
        int losses,
        int threeCrownWins,
        ClanRef clan,
        List<BattleLogEntry.Card> currentDeck,
        List<BattleLogEntry.Card> currentDeckSupportCards,
        RankedSeasonResult currentPathOfLegendSeasonResult,
        RankedSeasonResult lastPathOfLegendSeasonResult,
        RankedSeasonResult bestPathOfLegendSeasonResult,
        List<OwnedCard> cards
) {
    /**
     * 今シーズンの順位表に入っていない人にも、公式APIは前のシーズンの最終順位を今シーズンの rank として返す
     * (2026-11-01に4人で確認。レーティング2,247の人に、前のシーズン2,949のときの「695位」)。
     * 前のシーズンと同じ順位は今シーズンの順位として扱わない。たまたま同じ順位だった人も順位なしになるが、まれなので受け入れる。
     */
    public PlayerResponse {
        if (currentPathOfLegendSeasonResult != null && currentPathOfLegendSeasonResult.rank() != null
                && lastPathOfLegendSeasonResult != null
                && currentPathOfLegendSeasonResult.rank().equals(lastPathOfLegendSeasonResult.rank())) {
            currentPathOfLegendSeasonResult = new RankedSeasonResult(currentPathOfLegendSeasonResult.leagueNumber(),
                    currentPathOfLegendSeasonResult.trophies(), null);
        }
    }

    /** 今シーズンのランク戦の世界順位。順位を出せない(上位に入っていない・シーズンの切り替え直後)ときは null。 */
    public Integer currentRank() {
        return currentPathOfLegendSeasonResult != null && currentPathOfLegendSeasonResult.hasRank()
                ? currentPathOfLegendSeasonResult.rank() : null;
    }

    /** 世界順位がある人の今シーズンのレーティング。順位が無い人のレーティングは0などの意味の無い値なので null。 */
    public Integer currentRankedRating() {
        return currentRank() != null ? currentPathOfLegendSeasonResult.trophies() : null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClanRef(String tag, String name) {
    }

    /**
     * ランク戦(旧パス・オブ・レジェンド)のシーズン成績。trophies はレーティング。
     * 上位の順位に入っていないプレイヤーは rank が null、trophies が 0 になる
     * (今シーズンの rank に前のシーズンの順位が入って返る癖は、PlayerResponse のコンストラクタで直す)。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RankedSeasonResult(Integer leagueNumber, Integer trophies, Integer rank) {

        /**
         * 順位を出してよいか。シーズンが切り替わった直後は trophies が 0 に戻っても rank に前のシーズンの順位が残り、
         * 「今シーズン1位・レーティング0」と出てしまった(2026-10-05)。
         */
        public boolean hasRank() {
            return rank != null && trophies != null && trophies > 0;
        }
    }

    /**
     * 所持カード。公式APIは持っているカードだけを返す(育成途中のプレイヤーは8〜64枚など。2026-09-27・09-30に確認)。
     * 以前は「ほぼ全カードを含む」と考えていたが、全カードを持つ上位勢だけを見た誤りだった。
     * countが0でもlevel==maxLevelのことがある(手持ちを使い切って最大レベルにした場合)。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OwnedCard(int id, String name, int level, int maxLevel, int count, String rarity) {
    }
}
