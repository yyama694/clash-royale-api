package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.IcuMessageSource;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatterTest {

    /** シーズン90の終わり(日本時間 2027/1/4 18:00)。 */
    private static final Instant SEASON_END = Instant.parse("2027-01-04T09:00:00Z");

    private final TimeFormatter formatter = new TimeFormatter(IcuMessageSource.forBasename("messages"));

    @Test
    void 時間帯つきの日時はどの言語でも曜日とどこの時刻かまで書く() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("ja", "2027年1月4日(月) 18:00(日本時間)");
        expected.put("en", "Monday, January 4, 2027 at 9:00 AM (UTC)");
        expected.put("es", "lunes, 4 de enero de 2027, 9:00 (UTC)");
        expected.put("pt", "segunda-feira, 4 de janeiro de 2027 às 06:00 (horário de Brasília)");
        expected.put("de", "Montag, 4. Januar 2027 um 10:00 Uhr (deutsche Zeit)");
        expected.put("fr", "lundi 4 janvier 2027 à 10:00 (heure de Paris)");
        expected.put("it", "lunedì 4 gennaio 2027 alle ore 10:00 (ora italiana)");
        expected.put("ru", "понедельник, 4 января 2027 г. в 12:00 (МСК)");
        expected.put("tr", "4 Ocak 2027 Pazartesi 12:00 (TSİ)");
        expected.put("ko", "2027년 1월 4일 월요일 오후 6:00(한국 시간)");

        assertEquals(SupportedLanguages.SUPPORTED.size(), expected.size());
        expected.forEach((language, text) ->
                assertEquals(text, spaces(formatter.zoned(SEASON_END, Locale.forLanguageTag(language))), language));
    }

    @Test
    void 日付だけのときも同じ時間帯で数える() {
        assertEquals("1月4日", formatter.zonedDay(SEASON_END, Locale.JAPANESE));
        // 日本時間では翌日になる時刻。
        assertEquals("1月5日", formatter.zonedDay(Instant.parse("2027-01-04T15:00:00Z"), Locale.JAPANESE));
        assertEquals("Jan 4", formatter.zonedDay(Instant.parse("2027-01-04T15:00:00Z"), Locale.ENGLISH));
    }

    @Test
    void 時間帯のずれは夏時間も数える() {
        assertEquals(540, formatter.zoneOffsetMinutes(SEASON_END, Locale.JAPANESE));
        assertEquals(0, formatter.zoneOffsetMinutes(SEASON_END, Locale.ENGLISH));
        assertEquals(-180, formatter.zoneOffsetMinutes(SEASON_END, Locale.forLanguageTag("pt")));
        assertEquals(60, formatter.zoneOffsetMinutes(SEASON_END, Locale.GERMAN));
        assertEquals(120, formatter.zoneOffsetMinutes(Instant.parse("2027-07-05T09:00:00Z"), Locale.GERMAN));
    }

    @Test
    void 残り時間は1日を切ったら分まで書き_0の単位は書かない() {
        assertEquals("5日21時間", remaining("P5DT21H59M", "ja"));
        assertEquals("1日", remaining("P1DT59M", "ja"));
        assertEquals("23時間59分", remaining("PT23H59M59S", "ja"));
        assertEquals("2時間", remaining("PT2H", "ja"));
        assertEquals("45分", remaining("PT45M", "ja"));
        assertEquals("1分", remaining("PT10S", "ja"));
    }

    @Test
    void 残り時間は言語ごとの複数形で書く() {
        assertEquals("5 days, 21 hours", remaining("P5DT21H", "en"));
        assertEquals("1 day, 1 hour", remaining("P1DT1H", "en"));
        assertEquals("5 дней 21 час", remaining("P5DT21H", "ru"));
        assertEquals("2 дня 3 часа", remaining("P2DT3H", "ru"));
        assertEquals("5 Tage, 21 Stunden", remaining("P5DT21H", "de"));
        assertEquals("5 días y 21 horas", remaining("P5DT21H", "es"));
        assertEquals("5일 21시간", remaining("P5DT21H", "ko"));
    }

    @Test
    void 残り時間は数と単位の間で折り返さない() {
        assertEquals("5\u00A0Tage, 21\u00A0Stunden", formatter.remaining(Duration.parse("P5DT21H"), Locale.GERMAN));
    }

    private String remaining(String duration, String language) {
        return spaces(formatter.remaining(Duration.parse(duration), Locale.forLanguageTag(language)));
    }

    /** ICUは、午前午後の前などに改行しない空白を使う。見た目は同じなので、ふつうの空白にそろえて比べる。 */
    private static String spaces(String text) {
        return text.replaceAll("[\\u00A0\\u202F]", " ");
    }
}
