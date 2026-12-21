package com.example.clashroyaleapi.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SiteSectionTest {

    @Test
    void sitemapに載せる画面には言語のリンクも付く() {
        SiteSection.sitemapPaths().forEach(path ->
                assertTrue(SiteSection.has(path, SiteSection.Treatment.SITEMAP), path));
        assertTrue(SiteSection.has("/card/26000021", SiteSection.Treatment.SITEMAP));
        assertTrue(SiteSection.has("/", SiteSection.Treatment.SITEMAP));
    }

    @Test
    void プレイヤーとクランはsitemapの扱いにしない() {
        assertFalse(SiteSection.has("/player/2LC0Q90VJ", SiteSection.Treatment.SITEMAP));
        assertFalse(SiteSection.has("/clan/LVCU2UJU", SiteSection.Treatment.SITEMAP));
        assertFalse(SiteSection.has("/favorites", SiteSection.Treatment.SITEMAP));
        assertFalse(SiteSection.has("/cardsx", SiteSection.Treatment.SITEMAP));
    }

    @Test
    void フィードは通行証を求めずsitemapにも載せない() {
        for (SiteSection.Treatment treatment : SiteSection.Treatment.values()) {
            assertFalse(SiteSection.has(FeedController.PATH, treatment), treatment.name());
        }
    }

    @Test
    void sitemapの画面はどれも1回だけ載せる() {
        assertEquals(SiteSection.sitemapPaths().count(), SiteSection.sitemapPaths().distinct().count());
    }

    @Test
    void 確かめと送信の拒否の対象は区切りごとのパターンにする() {
        assertArrayEquals(new String[] {"/decks/**", "/player/**", "/clan/**"},
                SiteSection.pathPatterns(SiteSection.Treatment.HUMAN_CHECK));
        assertArrayEquals(new String[] {"/favorites/**", "/me/**", "/human-check/**", "/language/**"},
                SiteSection.pathPatterns(SiteSection.Treatment.CROSS_SITE_GUARD));
    }

    @Test
    void トップページはパターンにできない() {
        assertThrows(IllegalStateException.class, () -> SiteSection.pathPatterns(SiteSection.Treatment.SITEMAP));
    }
}
