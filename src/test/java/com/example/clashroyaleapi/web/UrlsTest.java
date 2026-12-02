package com.example.clashroyaleapi.web;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UrlsTest {

    @Test
    void パラメータはクエリの有無で区切りを選んで足す() {
        assertEquals("/player/ABC?lang=ja", Urls.withParam("/player/ABC", "lang", "ja"));
        assertEquals("/cards?sort=usage&lang=ja", Urls.withParam("/cards?sort=usage", "lang", "ja"));
        assertEquals("/cards?lang=ja", Urls.withParam("/cards?", "lang", "ja"));
        assertEquals("/cards?a=1&lang=ja", Urls.withParam("/cards?a=1&", "lang", "ja"));
    }

    @Test
    void 値の無いパラメータは名前だけを足し_ページ内の位置は最後に残す() {
        assertEquals("/player/ABC?lang=ja&favoriteLimit", Urls.withParam("/player/ABC?lang=ja", "favoriteLimit", null));
        assertEquals("/card/1?lang=ja#counters", Urls.withParam("/card/1#counters", "lang", "ja"));
    }

    @Test
    void 言語は対応言語のコードのときだけ足す() {
        assertEquals("/player/ABC?lang=ko", Urls.withLanguage("/player/ABC", "ko"));
        assertEquals("/player/ABC", Urls.withLanguage("/player/ABC", "pl"));
        assertEquals("/player/ABC", Urls.withLanguage("/player/ABC", null));
    }

    @Test
    void パスとクエリを分ける() {
        assertEquals("/cards", Urls.path("/cards?sort=usage#top"));
        assertEquals("/card/1", Urls.path("/card/1#a?b"));
        assertEquals("sort=usage", Urls.query("/cards?sort=usage#top"));
        assertEquals("", Urls.query("/card/1#a?b"));
    }

    @Test
    void 指定した名前のパラメータだけを除く() {
        assertEquals("sortBy=name&favoriteLimit",
                Urls.queryWithout("sortBy=name&lang=en&favoriteLimit", Set.of("lang")));
        assertEquals("", Urls.queryWithout("lang=en", Set.of("lang")));
        assertEquals(Set.of("a", "favoriteLimit"), Set.copyOf(Urls.paramNames("a=1&favoriteLimit").toList()));
    }
}
