package com.example.clashroyaleapi.web.view;

/**
 * 今シーズンのランク戦の成績。プレイヤー情報画面・トップページの「自分の成績」・お気に入り画面で同じものを出す。
 *
 * @param standing 世界の順位(「世界15位」)。順位の無い人はリーグの名前(「マスターI」)
 * @param rating   レーティング。順位のある人と天界の人だけにあり、それ以外は null
 */
public record RankedStandingView(String standing, Integer rating) {
}
