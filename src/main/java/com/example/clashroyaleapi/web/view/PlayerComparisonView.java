package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * 2人を見比べる画面。players と、各行の cells は、どちらも左の人・右の人の順。
 *
 * @param standings 「今日の対戦」の上に出す行(トロフィーと今シーズンのランク戦)
 * @param records   「今日の対戦」の下に出す行(直近・通算・過去のシーズンの成績)
 */
public record PlayerComparisonView(List<PlayerView> players, List<RowView> standings, List<RowView> records) {

    /** @param daily 「今日の対戦」を数える材料。日の区切りは閲覧者の時刻で決まるので、画面のスクリプトが数える */
    public record PlayerView(String pathTag, String tag, String name, DailyRecordView daily) {
    }

    public record RowView(String label, List<CellView> cells) {
    }

    /**
     * @param value  その人には無い値なら「—」
     * @param notes  値の補足(レーティングや勝率)
     * @param better もう1人より良いか。差が無いときと比べられないときは、2人とも false
     */
    public record CellView(String value, List<String> notes, boolean better) {
    }
}
