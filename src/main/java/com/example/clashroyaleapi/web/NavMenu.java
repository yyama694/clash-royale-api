package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.web.view.NavGroupView;
import com.example.clashroyaleapi.web.view.NavItemView;
import com.example.clashroyaleapi.web.view.NavMenuView;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 上部メニュー(ヘッダー)の項目。並びは画面に出す順。ランキング・デッキ・カードは押すと開く束にまとめ、画面を足しても
 * ヘッダーの幅が変わらないようにしている(2026-12-26。前は10項目が横に並び、スマホでは2〜4項目しか見えなかった)。
 * 今いる画面の項目は、項目ごとのパスの前方一致で一番長く当たったもの(/ranking/players/movements はランキングの動き、
 * /ranking/players は個人ランキング、/ranking はクランランキング)。SiteSection はパスの最初の区切りで分けているので、
 * ランキングの画面を見分けられない。
 * key はメニューから移った表示をビーコンで数える名前(nav=)にもなる。変えると access-check の集計が前の日とつながらない。
 */
public enum NavMenu {

    PLAYER_RANKING(Group.RANKING, "playerRanking", "nav.playerRanking", "/ranking/players"),
    MOVEMENTS(Group.RANKING, "movements", "nav.movements", "/ranking/players/movements"),
    CLAN_RANKING(Group.RANKING, "clanRanking", "nav.clanRanking", "/ranking"),
    SEASON_SCHEDULE(Group.RANKING, "seasonEnd", "seasonSchedule.heading", "/season"),
    SEASONS(Group.RANKING, "seasons", "seasons.heading", "/ranking/players/seasons"),
    TROPHIES(Group.RANKING, "trophies", "trophies.heading", "/trophies"),
    PLAYER_COUNT(Group.RANKING, "playerCount", "nav.playerCount", "/player-count"),
    DECKS(Group.DECKS, "decks", "decks.pageTitle", "/decks"),
    POPULAR_DECKS(Group.DECKS, "popularDecks", "decks.popular.heading", "/decks/popular"),
    WIN_RATES(Group.DECKS, "winRates", "decks.winRate.heading", "/decks/win-rates"),
    PROS(Group.DECKS, "pros", "nav.pros", "/pros"),
    CARDS(Group.CARDS, "cards", "cards.pageTitle", "/cards", "/card"),
    CARD_USAGE(Group.CARDS, "cardUsage", "cards.usage.heading", "/cards?sort=" + CardController.SORT_BY_USAGE),
    BALANCE(Group.CARDS, "balance", "nav.balance", "/balance"),
    QUIZ(null, "quiz", "nav.quiz", "/quiz"),
    /** 言語メニューの隣に☆だけで出す(文字で並べると、スマホ幅の1段に収まらない言語が多い)。 */
    FAVORITES(null, "favorites", "nav.favorites", "/favorites");

    private enum Group {
        RANKING("nav.ranking"),
        DECKS("nav.decks"),
        CARDS("nav.cards");

        private final String labelKey;

        Group(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private final Group group;
    private final String key;
    private final String labelKey;
    private final String path;
    /** この項目に入る画面のパス(その下の階層も含む)。先頭はリンク先。 */
    private final List<String> sections;

    NavMenu(Group group, String key, String labelKey, String path, String... otherSections) {
        this.group = group;
        this.key = key;
        this.labelKey = labelKey;
        this.path = path;
        this.sections = Stream.concat(Stream.of(path), Arrays.stream(otherSections)).toList();
    }

    /** @param sort 今の画面のURLの ?sort=(カード一覧と使用率ランキングはパスが同じで、これだけが違う)。無ければ null */
    public static NavMenuView menu(String currentPath, String sort) {
        NavMenu current = current(currentPath, sort).orElse(null);
        List<NavGroupView> groups = Arrays.stream(Group.values())
                .map(group -> new NavGroupView(group.labelKey, current != null && current.group == group,
                        Arrays.stream(values())
                                .filter(item -> item.group == group)
                                .map(item -> item.toView(current, currentPath, sort))
                                .toList()))
                .toList();
        return new NavMenuView(groups, QUIZ.toView(current, currentPath, sort),
                FAVORITES.toView(current, currentPath, sort));
    }

    private NavItemView toView(NavMenu current, String currentPath, String sort) {
        return new NavItemView(key, path, labelKey, this != current ? null
                : path.equals(currentPath) || path.equals(withSort(currentPath, sort)) ? "page" : "true");
    }

    /** どの項目にも入らない画面(トップページ・検索結果・プレイヤー情報・クラン情報・このサイトについてなど)は空。 */
    static Optional<NavMenu> current(String path, String sort) {
        String sorted = withSort(path, sort);
        NavMenu best = null;
        int bestLength = -1;
        for (NavMenu item : values()) {
            for (String section : item.sections) {
                if (section.length() > bestLength
                        && (path.equals(section) || sorted.equals(section) || path.startsWith(section + "/"))) {
                    best = item;
                    bestLength = section.length();
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private static String withSort(String path, String sort) {
        return sort == null ? path : path + "?sort=" + sort;
    }
}
