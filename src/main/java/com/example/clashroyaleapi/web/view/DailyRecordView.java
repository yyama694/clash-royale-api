package com.example.clashroyaleapi.web.view;

/**
 * プレイヤー情報画面の「日ごとの記録」の材料({@link com.example.clashroyaleapi.domain.DailyBattles})。
 * 画面のスクリプトが、ブラウザに残した前の日の分に足して日ごとに出す。時刻はUNIX秒。
 *
 * @param logFrom     対戦履歴に残っている一番古い対戦の時刻
 * @param playedTo    本人が戦った一番新しい対戦の時刻
 * @param battlesJson 古い順の [[時刻, 勝敗(1・-1・引き分け0), トロフィーの増減, レーティングの増減], ...]。無い増減は null
 */
public record DailyRecordView(long logFrom, long playedTo, String battlesJson) {
}
