package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * クラロワの人口の画面。人数はどれも推定。
 *
 * @param day    24時間以内に遊んだ人の数
 * @param week   7日以内に遊んだ人の数
 * @param month  30日以内に遊んだ人の数
 * @param weeks  週ごとの移り変わり。新しい順で、今の週は途中まで
 * @param method 数え方の説明
 */
public record PlayerCountView(String lead, String day, String week, String month, List<Week> weeks,
        List<String> method) {

    /** @param share クランに入っている人のうち、7日以内に遊んだ人の割合 */
    public record Week(String period, String share, String players) {
    }
}
