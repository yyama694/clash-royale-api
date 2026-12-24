package com.example.clashroyaleapi.service;

/**
 * カード画像1枚の、見せる大きさごとのURL。縮めた画像がまだ無いカード(出たばかりのもの)は、どれも元の画像のURL。
 *
 * @param large 元と同じ幅285px。カード詳細とクイズの大きな絵
 * @param thumb 幅190px。デッキと一覧(表示は40〜72pxで、画素の細かいスマホでも粗く見えない大きさ)
 * @param mini  幅95px。対戦履歴の小さなデッキとタワーユニットの行(表示は30px以下)
 */
public record CardIcon(String large, String thumb, String mini) {

    static CardIcon unscaled(String url) {
        return new CardIcon(url, url, url);
    }
}
