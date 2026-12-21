package com.example.clashroyaleapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebConfigTest {

    // InterceptorRegistry#addPathPatterns と同じ解釈(PathPatternParser)で当てはめる。
    private static boolean applies(String[] patterns, String path) {
        return Arrays.stream(patterns)
                .map(PathPatternParser.defaultInstance::parse)
                .anyMatch(pattern -> pattern.matches(PathContainer.parsePath(path)));
    }

    private static boolean humanCheckApplies(String path) {
        return applies(WebConfig.HUMAN_CHECK_PATHS, path);
    }

    @Test
    void 他サイトからの送信を拒否するのはCookieと通行証を変える画面() {
        for (String path : new String[] {
                "/favorites", "/favorites/players/2VG8GV9UV", "/favorites/clans/QP2LQJUP/remove", "/me/2VG8GV9UV",
                "/me/2VG8GV9UV/remove", "/human-check", "/human-check/press", "/language"}) {
            assertTrue(applies(WebConfig.CROSS_SITE_GUARD_PATHS, path), path);
        }
        for (String path : new String[] {"/", "/player/2VG8GV9UV", "/decks", "/beacon", "/favoritesx"}) {
            assertFalse(applies(WebConfig.CROSS_SITE_GUARD_PATHS, path), path);
        }
    }

    @Test
    void 通行証を確かめるのはプレイヤー_クラン_デッキの画面() {
        for (String path : new String[] {
                "/player/2VG8GV9UV", "/player/2VG8GV9UV/battles/20261130T000000.000Z", "/player/search",
                "/clan/QP2LQJUP", "/decks", "/decks/popular", "/decks/win-rates"}) {
            assertTrue(humanCheckApplies(path), path);
        }
    }

    @Test
    void ほかの画面と通行証を出す入口は確かめない() {
        for (String path : new String[] {
                "/", "/cards", "/card/26000021", "/ranking/players", "/pros", "/quiz", "/balance",
                "/human-check", "/human-check/press", "/beacon", "/robots.txt", "/sitemap.xml", "/decksx"}) {
            assertFalse(humanCheckApplies(path), path);
        }
    }
}
