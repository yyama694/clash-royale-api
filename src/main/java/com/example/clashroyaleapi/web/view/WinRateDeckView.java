package com.example.clashroyaleapi.web.view;

import java.util.List;

/**
 * デッキの勝率画面の1件。カードと形・タワーユニットは、使った人のうち最上位の人のもの。
 * レベルは人ごとに違うので出さない(cards の level は0)。
 *
 * @param top            使った人のうち最上位の人。今の上位に1人もいなければ null
 * @param firstBelowHalf 勝率の目安が50%未満のデッキのうち最初の1件。この前に区切りを出す
 */
public record WinRateDeckView(int winRatePercent, int battles, int wins, int players, TopPlayerView top,
                              List<CardView> cards, List<CardView> supportCards, DeckMetaView meta,
                              boolean firstBelowHalf) {

    public record TopPlayerView(int rank, String name, String pathTag) {
    }
}
