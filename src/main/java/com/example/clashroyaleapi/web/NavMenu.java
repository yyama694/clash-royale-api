package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.web.view.NavItemView;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 上部メニュー(ヘッダー)の項目。並びは画面に出す順。
 * 今いる画面の項目は、項目ごとのパスの前方一致で一番長く当たったもの(/ranking/players/movements はランキングの動き、
 * /ranking/players は個人ランキング、/ranking はクランランキング)。SiteSection はパスの最初の区切りで分けているので、
 * ランキングの3つを見分けられない。
 * key はメニューから移った表示をビーコンで数える名前(nav=)にもなる。変えると access-check の集計が前の日とつながらない。
 */
public enum NavMenu {

    SEARCH("search", "/", "/player/search", "/clan/search"),
    PLAYER_RANKING("playerRanking", "/ranking/players"),
    MOVEMENTS("movements", "/ranking/players/movements"),
    DECKS("decks", "/decks"),
    PROS("pros", "/pros"),
    CLAN_RANKING("clanRanking", "/ranking"),
    CARDS("cards", "/cards", "/card"),
    BALANCE("balance", "/balance"),
    QUIZ("quiz", "/quiz"),
    FAVORITES("favorites", "/favorites");

    private final String key;
    private final String path;
    /** この項目に入る画面のパス(その下の階層も含む)。先頭はリンク先。 */
    private final List<String> sections;

    NavMenu(String key, String path, String... otherSections) {
        this.key = key;
        this.path = path;
        this.sections = Stream.concat(Stream.of(path), Arrays.stream(otherSections)).toList();
    }

    public static List<NavItemView> items(String currentPath) {
        NavMenu current = current(currentPath).orElse(null);
        return Arrays.stream(values())
                .map(item -> new NavItemView(item.key, item.path, "nav." + item.key,
                        item != current ? null : item.path.equals(currentPath) ? "page" : "true"))
                .toList();
    }

    /** どの項目にも入らない画面(プレイヤー情報・クラン情報・このサイトについてなど)は空。 */
    static Optional<NavMenu> current(String path) {
        NavMenu best = null;
        int bestLength = -1;
        for (NavMenu item : values()) {
            for (String section : item.sections) {
                if (section.length() > bestLength && (path.equals(section) || path.startsWith(section + "/"))) {
                    best = item;
                    bestLength = section.length();
                }
            }
        }
        return Optional.ofNullable(best);
    }
}
