package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * シーズンの日程の画面。
 *
 * @param number           今のシーズンの番号
 * @param end              今のシーズンが終わる日時(どこの時刻かまで書いたもの)
 * @param endIso           同じ日時の &lt;time datetime&gt; に入れる値
 * @param endOffsetMinutes end の時間帯がUTCより何分進んでいるか。閲覧者の時間帯と違うときだけ、閲覧者の時刻も出すため
 * @param lead             今のシーズンがいつ終わるかの文
 * @param endsIn           残り時間
 * @param firstLeague      シーズンが切り替わると戻る、ランク戦のいちばん下のリーグの名前
 * @param seasons          今のシーズンから先の日程
 */
public record SeasonScheduleView(int number, String end, String endIso, int endOffsetMinutes, String lead,
        String endsIn, String firstLeague, List<Row> seasons) {

    public record Row(String name, String start, String end, boolean current) {
    }
}
