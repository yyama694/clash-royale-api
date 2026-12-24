package com.example.clashroyaleapi.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardGuideTest {

    @Test
    void 見出しの行と小見出しごとの段落と箇条書きを読む() {
        CardGuide guide = CardGuide.parse(List.of(
                "# コメント",
                "title: タイトル",
                "heading: 見出し",
                "note: 断り書き: コロンを含む",
                "",
                "## どんなカード?",
                "段落1",
                "段落2",
                "",
                "## 対策",
                "- 項目1",
                "- 項目2",
                "あとの段落",
                "- 項目3"));

        assertEquals("タイトル", guide.title());
        assertEquals("見出し", guide.heading());
        assertEquals("断り書き: コロンを含む", guide.note());
        assertEquals(2, guide.sections().size());

        CardGuide.Section first = guide.sections().get(0);
        assertEquals("どんなカード?", first.heading());
        assertEquals(List.of("段落1", "段落2"), first.blocks().stream().map(CardGuide.Block::text).toList());
        assertFalse(first.blocks().get(0).list());

        CardGuide.Section second = guide.sections().get(1);
        assertEquals(3, second.blocks().size());
        assertTrue(second.blocks().get(0).list());
        assertNull(second.blocks().get(0).text());
        assertEquals(List.of("項目1", "項目2"), second.blocks().get(0).items());
        assertEquals("あとの段落", second.blocks().get(1).text());
        assertEquals(List.of("項目3"), second.blocks().get(2).items());
    }

    @Test
    void 書き方が違えば読まずに知らせる() {
        assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(List.of(
                "title: t", "heading: h", "note: n", "unknown: x", "## 見出し", "本文")));
        assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(List.of(
                "heading: h", "note: n", "## 見出し", "本文")));
        assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(List.of(
                "title: t", "heading: h", "note: n")));
        assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(List.of(
                "title: t", "heading: h", "note: n", "## 空の見出し", "## 見出し", "本文")));
    }

    @Test
    void 差し込みに画面の一覧のカードの名前と割合を入れる() {
        CardGuide guide = CardGuide.parse(List.of(
                "title: t", "heading: h", "note: n",
                "## 使い方のコツ",
                "{partner1}({partnerRate1}%)・{partner2}({partnerRate2}%)と組む人が多く見られます。",
                "## 対策",
                "- 空を攻撃できるカードで守る",
                "- {weak1}・{weak2}などが苦手"));

        CardGuide filled = guide.fill(
                List.of(new CardGuide.Partner("スケルトン", 68), new CardGuide.Partner("ローリングウッド", 61),
                        new CardGuide.Partner("大砲", 46)),
                List.of("P.E.K.K.A", "$1\\ナイト", "ボムタワー"));

        assertEquals("スケルトン(68%)・ローリングウッド(61%)と組む人が多く見られます。",
                filled.sections().get(0).blocks().get(0).text());
        assertEquals(List.of("空を攻撃できるカードで守る", "P.E.K.K.A・$1\\ナイトなどが苦手"),
                filled.sections().get(1).blocks().get(0).items());
        assertEquals("t", filled.title());
        assertEquals("n", filled.note());
    }

    @Test
    void 入れるカードが足りない行だけを出さず_中身の無くなった小見出しも出さない() {
        CardGuide guide = CardGuide.parse(List.of(
                "title: t", "heading: h", "note: n",
                "## 使い方のコツ",
                "{partner1}({partnerRate1}%)と組む人が多く見られます。",
                "手で書いた文",
                "## 対策",
                "- 手で書いた項目",
                "- {weak1}・{weak2}などが苦手",
                "## 差し込みだけ",
                "- {weak3}が苦手"));

        CardGuide filled = guide.fill(List.of(), List.of("ナイト"));

        assertEquals(List.of("使い方のコツ", "対策"),
                filled.sections().stream().map(CardGuide.Section::heading).toList());
        assertEquals(List.of("手で書いた文"),
                filled.sections().get(0).blocks().stream().map(CardGuide.Block::text).toList());
        assertEquals(List.of("手で書いた項目"), filled.sections().get(1).blocks().get(0).items());
    }

    @Test
    void 差し込みの書き間違いは読まずに知らせる() {
        for (String line : List.of("{partner0}", "{partner6}", "{weakRate1}", "{weak1", "weak1}", "{Weak1}")) {
            assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(List.of(
                    "title: t", "heading: h", "note: n", "## 見出し", line)), line);
        }
        for (List<String> lines : List.of(
                List.of("title: {weak1}", "heading: h", "note: n", "## 見出し", "本文"),
                List.of("title: t", "heading: h", "note: {weak1}", "## 見出し", "本文"),
                List.of("title: t", "heading: h", "note: n", "## {weak1}", "本文"))) {
            assertThrows(IllegalArgumentException.class, () -> CardGuide.parse(lines), lines.toString());
        }
    }
}
