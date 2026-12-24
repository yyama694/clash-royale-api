package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.domain.CardGuide;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 本物の解説ファイル(cards/guides)を読み、書き方の誤りで起動できなくならないことを確かめる。 */
class CardGuideServiceTest {

    private static final int HOG_RIDER = 26000021;
    private static final int ELECTRO_GIANT = 26000085;
    private static final int ELITE_BARBARIANS = 26000043;
    private static final int[] ALL = {26000006, 26000009, HOG_RIDER, 26000033, 26000034, ELITE_BARBARIANS, 26000059,
            ELECTRO_GIANT, 28000004, 28000010};

    private final CardGuideService service = new CardGuideService();

    @Test
    void 書いたカードの日本語と英語の解説を読める() {
        for (int id : ALL) {
            assertTrue(service.guide(id, Locale.JAPANESE).isPresent(), "ja " + id);
            assertTrue(service.guide(id, Locale.ENGLISH).isPresent(), "en " + id);
        }
        assertEquals("ホグライダーの対策・使い方と使用率【クラロワ】",
                service.guide(HOG_RIDER, Locale.JAPANESE).orElseThrow().title());
    }

    @Test
    void どの解説も一緒に使われるカードと苦手なカードを手で書かず_集計から入れる() {
        List<CardGuide.Partner> partners = IntStream.rangeClosed(1, 5)
                .mapToObj(i -> new CardGuide.Partner("P" + i, 90 + i)).toList();
        List<String> weakCards = List.of("W1", "W2", "W3", "W4", "W5");
        for (int id : ALL) {
            String ja = text(service.guide(id, Locale.JAPANESE).orElseThrow().fill(partners, weakCards));
            assertTrue(ja.contains("世界上位1000人では、P1(91%)・P2(92%)・P3(93%)と組む人が多く見られます。"), ja);
            assertTrue(ja.contains("世界上位どうしの対戦では、W1・W2・W3などが入ったデッキに対して、"), ja);
            String en = text(service.guide(id, Locale.ENGLISH).orElseThrow().fill(partners, weakCards));
            assertTrue(en.contains(" often paired with P1 (91%), P2 (92%) and P3 (93%)."), en);
            assertTrue(en.contains(" win less often against decks with W1, W2 or W3 (see "), en);
        }
    }

    @Test
    void 集計の前は_集計から入れる文だけを出さない() {
        for (int id : ALL) {
            for (Locale locale : List.of(Locale.JAPANESE, Locale.ENGLISH)) {
                CardGuide guide = service.guide(id, locale).orElseThrow();
                CardGuide filled = guide.fill(List.of(), List.of());
                assertEquals(guide.sections().stream().map(CardGuide.Section::heading).toList(),
                        filled.sections().stream().map(CardGuide.Section::heading).toList());
                assertEquals(lines(guide) - 2, lines(filled), locale + " " + id);
            }
        }
    }

    @Test
    void 解説の無い言語では英語などを代わりに出さない() {
        assertTrue(service.guide(HOG_RIDER, Locale.of("es")).isEmpty());
        assertTrue(service.guide(HOG_RIDER, Locale.KOREAN).isEmpty());
    }

    @Test
    void 解説の無いカードには何も出さない() {
        assertTrue(service.guide(26000000, Locale.JAPANESE).isEmpty());
    }

    private static String text(CardGuide guide) {
        return String.join("\n", guide.sections().stream()
                .flatMap(section -> section.blocks().stream())
                .flatMap(block -> block.list() ? block.items().stream() : Stream.of(block.text()))
                .toList());
    }

    private static long lines(CardGuide guide) {
        return text(guide).lines().count();
    }
}
