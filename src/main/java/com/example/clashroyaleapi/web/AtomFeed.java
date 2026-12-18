package com.example.clashroyaleapi.web;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/** Atomフィードの文書を組み立てる。項目は新しい順に並べ、件数は MAX_ENTRIES までにする。 */
final class AtomFeed {

    static final int MAX_ENTRIES = 30;

    /**
     * @param id      項目を見分ける値。RSSのボットはこれで「新しい項目か」を判定するので、同じ項目の中身を
     *                差し替えて改めて知らせたいとき(バランス調整の暫定版→最終版)は変える
     * @param summary 無ければ null
     */
    record Entry(String id, String title, String url, String summary, Instant updated) {
    }

    private AtomFeed() {
    }

    static String render(String title, String feedUrl, String siteUrl, String language, List<Entry> entries) {
        List<Entry> sorted = entries.stream()
                .sorted(Comparator.comparing(Entry::updated).reversed())
                .limit(MAX_ENTRIES)
                .toList();
        Instant updated = sorted.isEmpty() ? Instant.EPOCH : sorted.getFirst().updated();
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<feed xmlns=\"http://www.w3.org/2005/Atom\" xml:lang=\"").append(escape(language))
                .append("\">\n");
        element(xml, "  ", "title", title);
        element(xml, "  ", "id", feedUrl);
        xml.append("  <link rel=\"self\" type=\"application/atom+xml\" href=\"").append(escape(feedUrl))
                .append("\"/>\n");
        xml.append("  <link rel=\"alternate\" type=\"text/html\" href=\"").append(escape(siteUrl)).append("\"/>\n");
        element(xml, "  ", "updated", timestamp(updated));
        // Atomでは、項目ごとに書かない限りフィードにauthorが要る。
        xml.append("  <author>\n");
        element(xml, "    ", "name", title);
        xml.append("  </author>\n");
        for (Entry entry : sorted) {
            xml.append("  <entry>\n");
            element(xml, "    ", "title", entry.title());
            element(xml, "    ", "id", entry.id());
            xml.append("    <link rel=\"alternate\" type=\"text/html\" href=\"").append(escape(entry.url()))
                    .append("\"/>\n");
            element(xml, "    ", "updated", timestamp(entry.updated()));
            if (entry.summary() != null) {
                element(xml, "    ", "summary", entry.summary());
            }
            xml.append("  </entry>\n");
        }
        return xml.append("</feed>\n").toString();
    }

    private static void element(StringBuilder xml, String indent, String name, String text) {
        xml.append(indent).append('<').append(name).append('>').append(escape(text)).append("</").append(name)
                .append(">\n");
    }

    private static String timestamp(Instant instant) {
        return instant.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    // プレイヤー名には < や & が入りうる。
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
