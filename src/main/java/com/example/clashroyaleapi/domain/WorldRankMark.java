package com.example.clashroyaleapi.domain;

import java.time.YearMonth;

/**
 * 世界の上位1000人に入ったことがある印(対戦相手の名前の横に出す)。
 *
 * @param finalSeason 過去のシーズンの最終順位ならそのシーズン。今シーズンの最高順位なら null
 */
public record WorldRankMark(int rank, YearMonth finalSeason) {

    public boolean currentSeason() {
        return finalSeason == null;
    }
}
