package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * トロフィーの分布の画面。
 *
 * @param lead   切りのよいトロフィーが上位何%かの文
 * @param rows   トロフィーの多い順
 * @param method 数え方の説明
 */
public record TrophyDistributionView(String lead, List<Row> rows, List<String> method) {

    /**
     * @param active        7日以内に遊んだ人の中で上位何%か
     * @param activePercent 同じ割合の数字。棒の長さに使う
     * @param members       クランに入っている人全員の中で上位何%か
     */
    public record Row(String trophies, String active, int activePercent, String members) {
    }
}
