package com.example.clashroyaleapi.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * カード詳細画面に出す、手で書いた解説(cards/guides/&lt;言語&gt;/&lt;カードID&gt;.txt の1ファイル分)。
 *
 * <p>ファイルの書き方:
 * <pre>
 * # コメント(「## 」以外の「#」で始まる行は読み飛ばす)
 * title: 画面のタイトル(検索結果に出る)
 * heading: 解説の欄の見出し
 * note: 欄の下に出す断り書き(書いた日と根拠)
 * ## 小見出し
 * 1行が1段落。空行は読み飛ばす
 * - 続いた「- 」の行は1つの箇条書き
 * </pre>
 *
 * <p>毎日変わるカード名と割合は手で書かず、本文に差し込みを書く。画面を出すときに、同じ画面の一覧のカードを入れる
 * (手で書くと、毎日変わる一覧と食い違っていくため)。
 * <pre>
 * {partner1} {partnerRate1}  「一緒に使われることが多いカード」の1番目の名前と、割合(%の数字だけ)
 * {weak1}                    「〇〇入りのデッキが苦手なカード」の1番目の名前
 * </pre>
 * 入れるカードが無い(集計の前や、一覧の枚数が足りない)ときは行ごと出さないので、いつも出したい文は別の行に書く。
 *
 * @param title    ページのタイトル。解説のあるカードだけ、ふだんのタイトルの代わりに使う
 * @param heading  解説の欄の見出し
 * @param sections 小見出しごとの中身(1つ以上)
 * @param note     欄の下の断り書き
 */
public record CardGuide(String title, String heading, List<Section> sections, String note) {

    private static final Pattern SLOT = Pattern.compile("\\{((?:partner|partnerRate)[1-%d]|weak[1-%d])}"
            .formatted(CardUsage.PARTNER_LIMIT, CardMatchups.LIST_LIMIT));

    public record Section(String heading, List<Block> blocks) {
    }

    /** 段落(items が空)か箇条書き(text が null)。 */
    public record Block(String text, List<String> items) {

        public boolean list() {
            return text == null;
        }
    }

    /** 一緒に使われることが多いカードの名前と割合(%)。 */
    public record Partner(String name, int percent) {
    }

    /** @throws IllegalArgumentException 書き方が違うとき(起動時に気づけるよう、黙って読み飛ばさない) */
    public static CardGuide parse(List<String> lines) {
        String title = null;
        String heading = null;
        String note = null;
        List<Section> sections = new ArrayList<>();
        String sectionHeading = null;
        List<Block> blocks = new ArrayList<>();
        List<String> items = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || (line.startsWith("#") && !line.startsWith("## "))) {
                continue;
            }
            boolean body = sectionHeading != null && !line.startsWith("## ");
            String withoutSlots = body ? SLOT.matcher(line).replaceAll("") : line;
            if (withoutSlots.contains("{") || withoutSlots.contains("}")) {
                throw new IllegalArgumentException("unknown or misplaced slot: " + line);
            }
            if (!line.startsWith("- ") && !items.isEmpty()) {
                blocks.add(new Block(null, List.copyOf(items)));
                items.clear();
            }
            if (line.startsWith("## ")) {
                if (sectionHeading != null) {
                    sections.add(section(sectionHeading, blocks));
                    blocks.clear();
                }
                sectionHeading = line.substring(3).strip();
            } else if (sectionHeading == null) {
                int colon = line.indexOf(':');
                String key = colon < 0 ? "" : line.substring(0, colon).strip();
                String value = colon < 0 ? "" : line.substring(colon + 1).strip();
                switch (key) {
                    case "title" -> title = value;
                    case "heading" -> heading = value;
                    case "note" -> note = value;
                    default -> throw new IllegalArgumentException("unknown header line: " + line);
                }
            } else if (line.startsWith("- ")) {
                items.add(line.substring(2).strip());
            } else {
                blocks.add(new Block(line, List.of()));
            }
        }
        if (!items.isEmpty()) {
            blocks.add(new Block(null, List.copyOf(items)));
        }
        if (sectionHeading != null) {
            sections.add(section(sectionHeading, blocks));
        }
        if (isBlank(title) || isBlank(heading) || isBlank(note) || sections.isEmpty()) {
            throw new IllegalArgumentException("title, heading, note and at least one section are required");
        }
        return new CardGuide(title, heading, List.copyOf(sections), note);
    }

    /**
     * 差し込みにカードを入れた解説。
     *
     * @param partners  一緒に使われることが多いカード(画面の一覧の順)。集計の前は空
     * @param weakCards 苦手なカードの名前(画面の一覧の順)。数えられるだけの対戦が無ければ空
     */
    public CardGuide fill(List<Partner> partners, List<String> weakCards) {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < partners.size(); i++) {
            values.put("partner" + (i + 1), partners.get(i).name());
            values.put("partnerRate" + (i + 1), String.valueOf(partners.get(i).percent()));
        }
        for (int i = 0; i < weakCards.size(); i++) {
            values.put("weak" + (i + 1), weakCards.get(i));
        }
        List<Section> filled = new ArrayList<>();
        for (Section section : sections) {
            List<Block> blocks = new ArrayList<>();
            for (Block block : section.blocks()) {
                if (block.list()) {
                    List<String> items = block.items().stream()
                            .flatMap(item -> fill(item, values).stream())
                            .toList();
                    if (!items.isEmpty()) {
                        blocks.add(new Block(null, items));
                    }
                } else {
                    fill(block.text(), values).ifPresent(text -> blocks.add(new Block(text, List.of())));
                }
            }
            if (!blocks.isEmpty()) {
                filled.add(new Section(section.heading(), List.copyOf(blocks)));
            }
        }
        return new CardGuide(title, heading, List.copyOf(filled), note);
    }

    /** 値の無い差し込みが1つでもあれば空。 */
    private static Optional<String> fill(String line, Map<String, String> values) {
        Matcher slot = SLOT.matcher(line);
        StringBuilder filled = new StringBuilder();
        while (slot.find()) {
            String value = values.get(slot.group(1));
            if (value == null) {
                return Optional.empty();
            }
            slot.appendReplacement(filled, Matcher.quoteReplacement(value));
        }
        return Optional.of(slot.appendTail(filled).toString());
    }

    private static Section section(String heading, List<Block> blocks) {
        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("empty section: " + heading);
        }
        return new Section(heading, List.copyOf(blocks));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
