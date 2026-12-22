package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.domain.BalanceUpdate;
import com.example.clashroyaleapi.domain.HumanPass;
import com.ibm.icu.lang.UScript;
import com.ibm.icu.text.DisplayContext;
import com.ibm.icu.text.LocaleDisplayNames;
import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.text.MessagePattern;
import com.ibm.icu.text.PluralRules;
import com.ibm.icu.util.ULocale;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * messages*.properties 同士の整合性を確認する。キーを片方の言語にだけ足す漏れは、画面を見ないと気付けないため。
 */
class MessagesConsistencyTest {

    private static final String PRIVACY_PREFIX = "privacy.";

    /**
     * 英語(基本ファイル)には無くてよいキー。カード名は公式APIの英語名をそのまま使い、
     * 国名・カード名の読み仮名は漢字の読みが要る言語に、カードの通称は通称が定着している言語にだけある。
     * プライバシーポリシーの本文は英語と日本語にだけあり、他の言語では英語版が出る(下のテストで英語と日本語をそろえる)。
     * クラロワクイズ(quiz.*)は2026-11-01に10言語にしたので、ほかの文言と同じく全言語にそろえる。
     */
    private static final List<String> LANGUAGE_SPECIFIC_PREFIXES =
            List.of("cardalias.", "cardreading.", "country.reading.", PRIVACY_PREFIX);

    private static Properties load(String name) throws IOException {
        try (InputStream in = MessagesConsistencyTest.class.getResourceAsStream("/" + name)) {
            Properties properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return properties;
        }
    }

    // card.pageTitle のような画面用のキーは全言語に要るので、カード名(英語名がキー)だけを除く。
    private static Set<String> sharedKeys(Properties properties) {
        return properties.stringPropertyNames().stream()
                .filter(key -> !isCardName(key))
                .filter(key -> LANGUAGE_SPECIFIC_PREFIXES.stream().noneMatch(key::startsWith))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** 基本ファイル(英語)と、英語以外の対応言語のファイル。言語を足したらここにも自動で入る。 */
    private static List<String> bundleFiles() {
        return SupportedLanguages.SUPPORTED.stream().map(MessagesConsistencyTest::bundleFile).toList();
    }

    private static String bundleFile(Locale locale) {
        return locale.equals(SupportedLanguages.INTERNATIONAL)
                ? "messages.properties"
                : "messages_" + locale.getLanguage() + ".properties";
    }

    @Test
    void プライバシーポリシーの本文は英語と日本語だけにそろって持つ() throws IOException {
        Set<String> english = privacyKeys(load("messages.properties"));

        assertFalse(english.isEmpty());
        for (String file : bundleFiles()) {
            Set<String> keys = privacyKeys(load(file));
            assertEquals(file.equals("messages_ja.properties") || file.equals("messages.properties") ? english : Set.of(),
                    keys, file);
        }
    }

    private static Set<String> privacyKeys(Properties properties) {
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith(PRIVACY_PREFIX))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** ボタンのページの「30日間は出ません」は、通行証の期限を文言に直接書いているため。 */
    @Test
    void ボタンのページの日数は通行証の期限と同じ() throws IOException {
        String days = String.valueOf(HumanPass.PASS_TTL.toDays());
        for (String file : bundleFiles()) {
            assertTrue(load(file).getProperty("humanCheck.remember").contains(days), file);
        }
    }

    /** 文言に無いキーは、画面にキーの名前(??キー_ja??)が出るだけでテストは通ってしまうため。 */
    @Test
    void テンプレートの固定のキーはすべて英語の文言にある() throws IOException {
        Properties english = load("messages.properties");
        Pattern fixedKey = Pattern.compile("#\\{([A-Za-z][A-Za-z0-9_.-]*)\\s*[}(]");
        Set<String> used = new TreeSet<>();
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path file : files.filter(file -> file.toString().endsWith(".html")).toList()) {
                Matcher matcher = fixedKey.matcher(Files.readString(file));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                    if (!english.containsKey(matcher.group(1))) {
                        missing.add(file.getFileName() + ": " + matcher.group(1));
                    }
                }
            }
        }
        assertTrue(used.size() > 400, "templates not found: " + used.size());
        assertEquals(Set.of(), missing);
    }

    @Test
    void 対応言語すべてで英語とキーが一致している() throws IOException {
        Set<String> english = sharedKeys(load("messages.properties"));
        for (String file : bundleFiles()) {
            Set<String> translated = sharedKeys(load(file));

            Set<String> missingInTranslation = new TreeSet<>(english);
            missingInTranslation.removeAll(translated);
            Set<String> missingInEnglish = new TreeSet<>(translated);
            missingInEnglish.removeAll(english);

            assertEquals(Set.of(), missingInTranslation, file + " に無いキー");
            assertEquals(Set.of(), missingInEnglish, "messages.properties に無いキー(" + file + ")");
        }
    }

    // 他の言語は上のテストで英語とそろうので、英語にあるかだけを見る。
    @Test
    void バランス調整のすべての項目と数でない値に名前がある() throws IOException {
        Properties english = load("messages.properties");
        try (InputStream in = MessagesConsistencyTest.class.getResourceAsStream("/balance/changes.tsv")) {
            List<String> lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            Set<String> missing = BalanceUpdate.parse(lines).stream()
                    .flatMap(update -> update.changes().stream())
                    .flatMap(change -> Stream.concat(Stream.of("balance.stat." + change.stat()),
                            Stream.of(change.before(), change.after()).filter(Objects::nonNull)
                                    .flatMap(value -> ViewMapper.balanceWordKey(value).stream())))
                    .filter(key -> !english.containsKey(key))
                    .collect(Collectors.toCollection(TreeSet::new));

            assertEquals(Set.of(), missing);
        }
    }

    @Test
    void 英語以外の対応言語はすべてのカード名を持つ() throws IOException {
        Set<String> japaneseCards = cardKeys(load("messages_ja.properties"));
        for (String file : bundleFiles()) {
            if (file.equals("messages.properties")) {
                continue;
            }
            assertEquals(japaneseCards, cardKeys(load(file)), file + " のカード名が日本語と揃っていない");
        }
    }

    @Test
    void すべてのメッセージがICUの書式として解釈できる() throws IOException {
        for (String file : bundleFiles()) {
            Properties properties = load(file);
            for (String key : properties.stringPropertyNames()) {
                try {
                    new MessageFormat(properties.getProperty(key), ULocale.ENGLISH);
                } catch (IllegalArgumentException e) {
                    fail(file + " の " + key + " がICUの書式として不正: " + e.getMessage());
                }
            }
        }
    }

    private static Set<String> cardKeys(Properties properties) {
        return properties.stringPropertyNames().stream()
                .filter(MessagesConsistencyTest::isCardName)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    // card.pageTitle のような画面用のキーと区別するため、英語名(大文字か数字で始まる)のものだけをカード名とみなす。
    private static boolean isCardName(String key) {
        return key.matches("card\\.[A-Z0-9].*");
    }

    /**
     * 数(#)を出す複数形は、その言語で必要な形をすべて書く。書き漏れた形はotherで出るので、ロシア語で
     * few を書き忘れると「2 побед」のような誤りになる(英語・日本語の画面を見ても気付けない)。
     * 必要な形は0〜1000の整数で実際に使われるものとする。フランス語・スペイン語などの many は100万単位にしか
     * 使われないので求めない。数を出さない複数形(ロシア語の動詞 сыграл/сыграли など)は、other で足りることがあるので対象外。
     */
    @Test
    void 数を出す複数形はその言語で必要な形をすべて持つ() throws IOException {
        Set<String> problems = new TreeSet<>();
        for (Locale locale : SupportedLanguages.SUPPORTED) {
            Set<String> required = requiredPluralForms(locale);
            String file = bundleFile(locale);
            Properties properties = load(file);
            for (String key : properties.stringPropertyNames()) {
                Set<String> missing = missingPluralForms(properties.getProperty(key), required);
                if (!missing.isEmpty()) {
                    problems.add(file + " の " + key + " に " + missing + " が無い");
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void 複数形の書き漏れの判定() {
        Locale russian = Locale.forLanguageTag("ru");
        assertEquals(Set.of("few", "many", "one"), requiredPluralForms(russian));
        assertEquals(Set.of("one", "other"), requiredPluralForms(Locale.forLanguageTag("fr")));
        assertEquals(Set.of("other"), requiredPluralForms(Locale.JAPANESE));

        assertEquals(Set.of("few"), missingPluralForms(
                "{0, plural, one{# победа} many{# побед} other{# победы}}", requiredPluralForms(russian)));
        assertEquals(Set.of(), missingPluralForms(
                "{0, plural, one{# победа} few{# победы} many{# побед} other{# победы}}", requiredPluralForms(russian)));
        // 数を出さない複数形(動詞の語形だけを変える)は対象外。
        assertEquals(Set.of(), missingPluralForms("{0, plural, one{сыграл} other{сыграли}}", requiredPluralForms(russian)));
    }

    private static Set<String> requiredPluralForms(Locale locale) {
        PluralRules rules = PluralRules.forLocale(ULocale.forLocale(locale));
        return IntStream.rangeClosed(0, 1000)
                .mapToObj(n -> rules.select(n))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> missingPluralForms(String message, Set<String> required) {
        MessagePattern pattern = new MessagePattern(message);
        Set<String> missing = new TreeSet<>();
        for (int start = 0; start < pattern.countParts(); start++) {
            MessagePattern.Part part = pattern.getPart(start);
            if (part.getType() != MessagePattern.Part.Type.ARG_START
                    || part.getArgType() != MessagePattern.ArgType.PLURAL) {
                continue;
            }
            Set<String> selectors = new TreeSet<>();
            boolean showsNumber = false;
            for (int i = start + 1; i < pattern.getLimitPartIndex(start); i++) {
                MessagePattern.Part inner = pattern.getPart(i);
                if (inner.getType() == MessagePattern.Part.Type.ARG_SELECTOR) {
                    selectors.add(pattern.getSubstring(inner));
                } else if (inner.getType() == MessagePattern.Part.Type.REPLACE_NUMBER) {
                    showsNumber = true;
                }
            }
            if (showsNumber) {
                required.stream().filter(form -> !selectors.contains(form)).forEach(missing::add);
            }
        }
        return missing;
    }

    /** 差し込む値({0}・複数形の#)の直前のイタリア語の定冠詞。前置詞と合わさった形(del・ai など)と省略形(l’・dell’ など)も含む。 */
    private static final Pattern ITALIAN_ARTICLE_BEFORE_ARGUMENT = Pattern.compile(
            "(?iU)(?<![\\p{L}’'])(il|lo|la|i|gli|le|al|allo|alla|ai|agli|alle|dal|dallo|dalla|dai|dagli|dalle"
                    + "|del|dello|della|dei|degli|delle|nel|nello|nella|nei|negli|nelle"
                    + "|sul|sullo|sulla|sui|sugli|sulle|col|coi)\\s+⁨?(\\{\\d|#)"
                    + "|(?<!\\p{L})(l|all|dall|dell|nell|sull)(’|'')⁨?(\\{\\d|#)");

    /** 冠詞の直後でも、値が定数で形が変わらないもの(勝率の画面の、1人の対戦の割合の上限30%)。 */
    private static final Set<String> ITALIAN_CONSTANT_AFTER_ARTICLE = Set.of("decks.winRate.lead");

    /**
     * イタリア語の冠詞は続く語の読みで形が変わり、数の前でも「il 5 → l’8・l’11・l’80」「dei 5 → degli 8」
     * 「alle 2 → all’una(1時)」となる。差し込む日付・割合・人数・順位・時刻の直前に冠詞を置くと、
     * 8日・11日や8%・11人のときだけ誤りになり、画面を見ても気付きにくい(2026-12-08にまとめて直した)。
     * 値の直前には冠詞を置かず、「in data {0}」「i migliori # giocatori」「…: {0}%」「alle ore {0}」のように言い換える。
     */
    @Test
    void イタリア語は差し込む値の直前に冠詞を置かない() throws IOException {
        Properties italian = load("messages_it.properties");
        Set<String> found = italian.stringPropertyNames().stream()
                .filter(key -> !ITALIAN_CONSTANT_AFTER_ARTICLE.contains(key))
                .filter(key -> hasArticleBeforeArgument(italian.getProperty(key)))
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of(), found);
    }

    @Test
    void イタリア語の値の直前の冠詞の判定() {
        assertTrue(hasArticleBeforeArgument("Bilanciamenti del {0,date,::yMMMMd}"));
        assertTrue(hasArticleBeforeArgument("Vedi {0, plural, one{questo mazzo} other{i mazzi dei # giocatori}}"));
        assertTrue(hasArticleBeforeArgument("{0, plural, one{Il miglior clan} other{I # migliori clan}}"));
        assertTrue(hasArticleBeforeArgument("dalla posizione {3, number, integer} alla {4, number, integer}"));
        assertTrue(hasArticleBeforeArgument("Nuove domande ogni giorno alle {0}"));
        assertTrue(hasArticleBeforeArgument("è adesso nell’{0}%"));
        assertTrue(hasArticleBeforeArgument("le statistiche del ⁨{0}⁩"));
        assertFalse(hasArticleBeforeArgument("Valori del gioco in data {0,date,::yMMMMd}"));
        assertFalse(hasArticleBeforeArgument("Vedi i mazzi di tutti e # i giocatori"));
        assertFalse(hasArticleBeforeArgument("dalla posizione {3, number, integer} alla posizione {4, number, integer}"));
        assertFalse(hasArticleBeforeArgument("Nuove domande ogni giorno alle ore {0}"));
        assertFalse(hasArticleBeforeArgument("i mazzi con ⁨{0}⁩ e di ⁨{1}⁩"));
    }

    private static boolean hasArticleBeforeArgument(String message) {
        return ITALIAN_ARTICLE_BEFORE_ARGUMENT.matcher(message).find();
    }

    @Test
    void 漢字で始まるカード名にはすべて読み仮名がある() throws IOException {
        Properties japanese = load("messages_ja.properties");
        Set<String> missing = new TreeSet<>();
        for (String key : cardKeys(japanese)) {
            String name = japanese.getProperty(key);
            String rawName = key.substring("card.".length());
            if (UScript.getScript(name.codePointAt(0)) == UScript.HAN
                    && !japanese.containsKey("cardreading." + rawName)) {
                missing.add(rawName + "=" + name);
            }
        }
        assertTrue(missing.isEmpty(), "読み仮名(cardreading.*)が無いカード: " + missing);
    }

    @Test
    void 漢字で始まる国名にはすべて読み仮名がある() throws IOException {
        Properties japanese = load("messages_ja.properties");
        LocaleDisplayNames names = LocaleDisplayNames.getInstance(ULocale.JAPANESE, DisplayContext.LENGTH_SHORT);

        Set<String> missing = new TreeSet<>();
        for (String code : Locale.getISOCountries()) {
            String name = names.regionDisplayName(code);
            if (UScript.getScript(name.codePointAt(0)) == UScript.HAN
                    && !japanese.containsKey("country.reading." + code)) {
                missing.add(code + "=" + name);
            }
        }
        assertTrue(missing.isEmpty(), "読み仮名(country.reading.*)が無い国: " + missing);
    }
}
