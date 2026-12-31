package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.web.view.NavGroupView;
import com.example.clashroyaleapi.web.view.NavItemView;
import com.example.clashroyaleapi.web.view.NavMenuView;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NavMenuTest {

    @Test
    void ランキングの画面は一番長く一致した項目にする() {
        assertEquals(Optional.of(NavMenu.PLAYER_RANKING), NavMenu.current("/ranking/players", null));
        assertEquals(Optional.of(NavMenu.MOVEMENTS), NavMenu.current("/ranking/players/movements", null));
        assertEquals(Optional.of(NavMenu.MOVEMENTS), NavMenu.current("/ranking/players/movements/2026-12-18", null));
        assertEquals(Optional.of(NavMenu.SEASONS), NavMenu.current("/ranking/players/seasons", null));
        assertEquals(Optional.of(NavMenu.SEASONS), NavMenu.current("/ranking/players/seasons/2026-11", null));
        assertEquals(Optional.of(NavMenu.CLAN_RANKING), NavMenu.current("/ranking", null));
        assertEquals(Optional.of(NavMenu.SEASON_SCHEDULE), NavMenu.current("/season", null));
    }

    @Test
    void デッキとカードの画面はそれぞれの項目に入る() {
        assertEquals(Optional.of(NavMenu.DECKS), NavMenu.current("/decks", null));
        assertEquals(Optional.of(NavMenu.POPULAR_DECKS), NavMenu.current("/decks/popular", null));
        assertEquals(Optional.of(NavMenu.WIN_RATES), NavMenu.current("/decks/win-rates", null));
        assertEquals(Optional.of(NavMenu.CARDS), NavMenu.current("/card/26000021", null));
        assertEquals(Optional.of(NavMenu.BALANCE), NavMenu.current("/balance/2026-12-03", null));
    }

    @Test
    void カード一覧は使用率順のときだけ使用率ランキングの項目にする() {
        assertEquals(Optional.of(NavMenu.CARDS), NavMenu.current("/cards", null));
        assertEquals(Optional.of(NavMenu.CARDS), NavMenu.current("/cards", "rarity"));
        assertEquals(Optional.of(NavMenu.CARD_USAGE), NavMenu.current("/cards", "usage"));
        assertEquals(Optional.of(NavMenu.PLAYER_RANKING), NavMenu.current("/ranking/players", "usage"));
    }

    @Test
    void メニューに無い画面はどの項目にも入らない() {
        for (String path : List.of("/", "/player/search", "/clan/search", "/player/2LC0Q90VJ",
                "/player/2LC0Q90VJ/battles/20261218T120000.000Z", "/clan/LVCU2UJU", "/about", "/cardsx", "/rankings")) {
            assertEquals(Optional.empty(), NavMenu.current(path, null), path);
        }
    }

    @Test
    void リンク先そのものならpage_その下の画面ならtrueを付け_ほかの項目には付けない() {
        assertEquals("page", ariaCurrent("/ranking/players", null, "playerRanking"));
        assertEquals("true", ariaCurrent("/card/26000021", null, "cards"));
        assertEquals("page", ariaCurrent("/cards", "usage", "cardUsage"));
        assertNull(ariaCurrent("/cards", "usage", "cards"));
        assertEquals("page", ariaCurrent("/quiz", null, "quiz"));
        assertEquals("page", ariaCurrent("/favorites", null, "favorites"));

        assertEquals(1, items(NavMenu.menu("/decks/popular", null)).filter(i -> i.ariaCurrent() != null).count());
        assertEquals(0, items(NavMenu.menu("/player/2LC0Q90VJ", null)).filter(i -> i.ariaCurrent() != null).count());
    }

    @Test
    void 今いる画面の入った束だけに印を付ける() {
        assertEquals(List.of("nav.decks"), currentGroups("/pros"));
        assertEquals(List.of("nav.cards"), currentGroups("/balance"));
        assertEquals(List.of(), currentGroups("/quiz"));
        assertEquals(List.of(), currentGroups("/"));
    }

    /** key はビーコンの nav= で数える名前なので、access-check の集計とそろえておく。 */
    @Test
    void 束の並びと中の項目の名前() {
        NavMenuView menu = NavMenu.menu("/", null);

        assertEquals(List.of("nav.ranking", "nav.decks", "nav.cards"),
                menu.groups().stream().map(NavGroupView::labelKey).toList());
        assertEquals(List.of("playerRanking", "movements", "clanRanking", "seasonEnd", "seasons", "trophies", "playerCount",
                "decks", "popularDecks", "winRates", "pros",
                "cards", "cardUsage", "balance", "quiz", "favorites"), items(menu).map(NavItemView::key).toList());
        assertEquals("/cards?sort=usage", menu.groups().get(2).items().get(1).path());
    }

    private static List<String> currentGroups(String path) {
        return NavMenu.menu(path, null).groups().stream().filter(NavGroupView::current)
                .map(NavGroupView::labelKey).toList();
    }

    private static Stream<NavItemView> items(NavMenuView menu) {
        return Stream.concat(menu.groups().stream().flatMap(group -> group.items().stream()),
                Stream.of(menu.quiz(), menu.favorites()));
    }

    private static String ariaCurrent(String path, String sort, String key) {
        return items(NavMenu.menu(path, sort))
                .filter(item -> item.key().equals(key))
                .map(NavItemView::ariaCurrent)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
}
