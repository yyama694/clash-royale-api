package com.example.clashroyaleapi.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * プレイヤー名・クラン名などに含まれる、ゲーム内の文字装飾タグを扱う。
 * 公式APIは <c2>Name のような色指定タグをそのまま返す(2026-09-17時点で上位プレイヤーの名前に多数)。
 * 実データでは <c0>〜<c9> で閉じタグが無い形が多いが、色の16進指定と閉じタグ </c> も取り除く。
 */
public final class GameText {

    private static final Pattern FORMATTING_TAG = Pattern.compile("<c[0-9A-Fa-f]*>|</c>");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    // ラテン文字・キリル文字などのアクセント記号。日本語の濁点(U+3099)はこの範囲に無いので「ガ」は「カ」にならない。
    private static final Pattern COMBINING_DIACRITICS = Pattern.compile("[\\u0300-\\u036f]");

    private GameText() {
    }

    public static String stripFormatting(String text) {
        if (text == null) {
            return null;
        }
        String stripped = FORMATTING_TAG.matcher(text).replaceAll("").strip();
        // タグだけの名前は空になるため、何も表示されないよりは元の値を出す。
        return stripped.isEmpty() ? text : stripped;
    }

    /**
     * 名前どうしを比べるためのキー。名前検索の索引のキーにもなるので、規則を変えたら PlayerNameIndex.NORMALIZATION_VERSION を上げる。
     * アクセント記号の有無(José/Jose)と、ひらがな・カタカナの違い(ゆうき/ユウキ)は区別しない。
     * 名前の正確な表記を知らずに探す人が多いため。カード一覧の絞り込み(cards.html)と同じ寄せ方にしている。
     * トルコ語の点の無い ı も i に寄せる。小文字化で「KILIÇ」は「kilic」になるので、「kılıç」と打った人が見つけられないため。
     */
    public static String searchKey(String name) {
        if (name == null) {
            return "";
        }
        String text = Normalizer.normalize(stripFormatting(name), Normalizer.Form.NFKD);
        text = Normalizer.normalize(COMBINING_DIACRITICS.matcher(text).replaceAll(""), Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
        return SPACES.matcher(foldLetters(text)).replaceAll(" ").strip();
    }

    private static String foldLetters(String text) {
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 'ぁ' && c <= 'ゖ') {
                result.append((char) (c + 0x60));
            } else {
                result.append(c == 'ı' ? 'i' : c);
            }
        }
        return result.toString();
    }
}
