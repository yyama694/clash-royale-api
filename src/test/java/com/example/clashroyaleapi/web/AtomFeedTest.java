package com.example.clashroyaleapi.web;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtomFeedTest {

    private static AtomFeed.Entry entry(String id, String updated) {
        return new AtomFeed.Entry(id, "title " + id, "https://example.com/" + id + "?lang=ja&from=rss", null,
                Instant.parse(updated));
    }

    @Test
    void 項目は新しい順に並べフィードの更新時刻は最新の項目() {
        String xml = AtomFeed.render("Feed", "https://example.com/feed.xml?lang=ja", "https://example.com/", "ja",
                List.of(entry("old", "2026-12-01T00:00:00Z"), entry("new", "2026-12-08T00:00:00Z")));

        assertTrue(xml.indexOf("<id>new</id>") < xml.indexOf("<id>old</id>"), xml);
        assertTrue(xml.contains("<feed xmlns=\"http://www.w3.org/2005/Atom\" xml:lang=\"ja\">"), xml);
        assertTrue(xml.contains("  <updated>2026-12-08T00:00:00Z</updated>\n  <author>"), xml);
        assertTrue(xml.contains("href=\"https://example.com/new?lang=ja&amp;from=rss\""), xml);
        assertFalse(xml.contains("<summary>"), xml);
    }

    @Test
    void 件数は上限までで古い項目から落とす() {
        List<AtomFeed.Entry> entries = IntStream.range(0, AtomFeed.MAX_ENTRIES + 5)
                .mapToObj(day -> entry("d" + day, Instant.parse("2026-11-01T00:00:00Z").plusSeconds(86_400L * day)
                        .toString()))
                .toList();

        String xml = AtomFeed.render("Feed", "f", "s", "en", entries);

        assertEquals(AtomFeed.MAX_ENTRIES, xml.split("<entry>").length - 1);
        assertFalse(xml.contains("<id>d0</id>"), xml);
        assertTrue(xml.contains("<id>d" + (AtomFeed.MAX_ENTRIES + 4) + "</id>"), xml);
    }

    @Test
    void プレイヤー名の記号はエスケープする() {
        String xml = AtomFeed.render("Feed", "f", "s", "en", List.of(new AtomFeed.Entry("id", "<Tom & \"Jerry\">",
                "u", "a < b", Instant.parse("2026-12-01T00:00:00Z"))));

        assertTrue(xml.contains("<title>&lt;Tom &amp; &quot;Jerry&quot;&gt;</title>"), xml);
        assertTrue(xml.contains("<summary>a &lt; b</summary>"), xml);
    }

    @Test
    void 項目が無ければ更新時刻は1970年() {
        assertTrue(AtomFeed.render("Feed", "f", "s", "en", List.of()).contains("<updated>1970-01-01T00:00:00Z"));
    }
}
