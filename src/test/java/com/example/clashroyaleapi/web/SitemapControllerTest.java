package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.IcuMessageSource;
import com.example.clashroyaleapi.config.IndexNowProperties;
import com.example.clashroyaleapi.config.PlayerIndexProperties;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SitemapControllerTest {

    // robots.txt と llms.txt は公式APIもサービスも使わない。
    private final SitemapController controller = new SitemapController(null, null, null, null, null, null,
            new GlobalModelAttributes(new PlayerIndexProperties("data", false)),
            new LabelResolver(IcuMessageSource.forBasename("messages")),
            new IndexNowProperties(false, "abcdefgh12", "https://example.com", "0 30 0 * * *"));

    @Test
    void robots_txtは名指しのグループにも共通の禁止を書き_プレビューのボットには組み合わせを止めない() {
        assertEquals("""
                User-agent: *
                Disallow: /favorites
                Disallow: /beacon
                Disallow: /player/*/battles/
                Disallow: /*card=*card=
                Disallow: /decks/popular?*card=
                Disallow: /*sortBy=
                Disallow: /clan/*/mates
                Disallow: /player/*/compare/

                User-agent: ShapBot
                Crawl-delay: 5
                Disallow: /favorites
                Disallow: /beacon
                Disallow: /player/*/battles/
                Disallow: /*card=*card=
                Disallow: /decks/popular?*card=
                Disallow: /*sortBy=
                Disallow: /clan/*/mates
                Disallow: /player/*/compare/

                User-agent: ClaudeBot
                Crawl-delay: 1
                Disallow: /favorites
                Disallow: /beacon
                Disallow: /player/*/battles/
                Disallow: /*card=*card=
                Disallow: /decks/popular?*card=
                Disallow: /*sortBy=
                Disallow: /clan/*/mates
                Disallow: /player/*/compare/

                User-agent: Twitterbot
                User-agent: facebookexternalhit
                User-agent: Discordbot
                User-agent: Slackbot
                Disallow: /favorites
                Disallow: /beacon
                Disallow: /player/*/battles/

                Sitemap: http://localhost/sitemap.xml
                Sitemap: http://localhost/sitemap-players.xml
                Sitemap: http://localhost/sitemap-clans.xml
                """, controller.robots(new MockHttpServletRequest("GET", "/robots.txt")));
    }

    @Test
    void llms_txtの埋め込みはすべて値に置き換わる() {
        String text = controller.llms(new MockHttpServletRequest("GET", "/llms.txt"));

        assertTrue(text.startsWith("# Princess Tower\n"), text);
        assertTrue(text.contains("http://localhost/quiz"), text);
        assertTrue(text.contains("- Available languages: ja, en, es,"), text);
        assertFalse(text.contains("{"), text);
        assertFalse(text.contains("%s"), text);
    }
}
