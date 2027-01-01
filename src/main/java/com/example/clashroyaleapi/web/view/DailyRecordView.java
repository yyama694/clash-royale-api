package com.example.clashroyaleapi.web.view;

/**
 * プレイヤー情報画面の「日ごとの記録」と、2人を見比べる画面の「今日の対戦」の材料
 * ({@link com.example.clashroyaleapi.domain.DailyBattles})。
 * 画面のスクリプトが、ブラウザに残した前の日の分に足して日ごとに数える。時刻はUNIX秒。
 *
 * @param logFrom     対戦履歴に残っている一番古い対戦の時刻。数える対戦が無ければ null
 * @param playedTo    本人が戦った一番新しい対戦の時刻。数える対戦が無ければ null
 * @param battlesJson 古い順の [[時刻, 勝敗(1・-1・引き分け0), トロフィーの増減, レーティングの増減], ...]。無い増減は null。
 *                    対戦履歴を取れなかったときは、全体が null
 */
public record DailyRecordView(Long logFrom, Long playedTo, String battlesJson) {

    public static final DailyRecordView UNAVAILABLE = new DailyRecordView(null, null, null);
    public static final DailyRecordView NO_BATTLES = new DailyRecordView(null, null, "[]");

    /** ブラウザに残す日数(1人あたり)。 */
    public int maxDays() {
        return 30;
    }
}
