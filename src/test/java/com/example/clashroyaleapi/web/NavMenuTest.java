package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.web.view.NavItemView;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavMenuTest {

    @Test
    void ランキングの3つは長く当たる方の項目にする() {
        assertEquals(Optional.of(NavMenu.PLAYER_RANKING), NavMenu.current("/ranking/players"));
        assertEquals(Optional.of(NavMenu.MOVEMENTS), NavMenu.current("/ranking/players/movements"));
        assertEquals(Optional.of(NavMenu.MOVEMENTS), NavMenu.current("/ranking/players/movements/2026-12-18"));
        assertEquals(Optional.of(NavMenu.PLAYER_RANKING), NavMenu.current("/ranking/players/seasons/2026-11"));
        assertEquals(Optional.of(NavMenu.CLAN_RANKING), NavMenu.current("/ranking"));
    }

    @Test
    void 項目の下の画面もその項目にする() {
        assertEquals(Optional.of(NavMenu.CARDS), NavMenu.current("/card/26000021"));
        assertEquals(Optional.of(NavMenu.DECKS), NavMenu.current("/decks/popular"));
        assertEquals(Optional.of(NavMenu.DECKS), NavMenu.current("/decks/win-rates"));
        assertEquals(Optional.of(NavMenu.BALANCE), NavMenu.current("/balance/2026-12-03"));
        assertEquals(Optional.of(NavMenu.SEARCH), NavMenu.current("/player/search"));
        assertEquals(Optional.of(NavMenu.SEARCH), NavMenu.current("/clan/search"));
    }

    @Test
    void メニューに無い画面はどの項目にもしない() {
        assertEquals(Optional.empty(), NavMenu.current("/player/2LC0Q90VJ"));
        assertEquals(Optional.empty(), NavMenu.current("/player/2LC0Q90VJ/battles/20261218T120000.000Z"));
        assertEquals(Optional.empty(), NavMenu.current("/clan/LVCU2UJU"));
        assertEquals(Optional.empty(), NavMenu.current("/about"));
        // 区切りの途中で一致しただけのパスは入れない。
        assertEquals(Optional.empty(), NavMenu.current("/cardsx"));
        assertEquals(Optional.empty(), NavMenu.current("/rankings"));
    }

    @Test
    void リンク先そのものならpage_その下の画面ならtrueを付け_ほかの項目には付けない() {
        assertEquals("page", ariaCurrent("/ranking/players", "playerRanking"));
        assertEquals("true", ariaCurrent("/card/26000021", "cards"));
        assertEquals("page", ariaCurrent("/", "search"));
        assertEquals("true", ariaCurrent("/player/search", "search"));

        List<NavItemView> items = NavMenu.items("/decks/popular");
        assertEquals(1, items.stream().filter(item -> item.ariaCurrent() != null).count());
        assertTrue(NavMenu.items("/player/2LC0Q90VJ").stream().allMatch(item -> item.ariaCurrent() == null));
    }

    /** key はビーコンの nav= で数える名前なので、access-check の集計とそろえておく。 */
    @Test
    void 項目の並びと名前と文言のキー() {
        List<NavItemView> items = NavMenu.items("/");
        assertEquals(List.of("search", "playerRanking", "movements", "decks", "pros", "clanRanking", "cards",
                "balance", "quiz", "favorites"), items.stream().map(NavItemView::key).toList());
        assertEquals("/ranking/players/movements", items.get(2).path());
        assertEquals("nav.clanRanking", items.get(5).labelKey());
    }

    private static String ariaCurrent(String path, String key) {
        return NavMenu.items(path).stream()
                .filter(item -> item.key().equals(key))
                .map(NavItemView::ariaCurrent)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
}
