package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.ApiTimestamp;
import com.example.clashroyaleapi.web.view.TimeView;

import com.ibm.icu.text.DateFormat;
import com.ibm.icu.text.MeasureFormat;
import com.ibm.icu.util.Measure;
import com.ibm.icu.util.MeasureUnit;
import com.ibm.icu.util.TimeZone;
import com.ibm.icu.util.ULocale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Date;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * 公式APIの日時(常にUTC)を表示用にする。
 * 閲覧者のタイムゾーンはサーバーから分からない(Accept-Languageは言語であって居場所ではない)ため、
 * 変換はブラウザ側の Intl.DateTimeFormat に任せ、ここではその材料と、スクリプトが動かない場合の表記を作る。
 */
@Component
public class TimeFormatter {

    private final MessageSource messageSource;

    public TimeFormatter(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public TimeView apiTimestamp(String raw, Locale locale) {
        return ApiTimestamp.parse(raw)
                .map(instant -> instant(instant, locale))
                .orElseGet(() -> new TimeView(null, raw));
    }

    public TimeView instant(Instant instant, Locale locale) {
        Locale displayLocale = SupportedLanguages.displayLocale(locale);
        String utcText = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(displayLocale)
                .withZone(ZoneOffset.UTC)
                .format(instant);
        return new TimeView(instant.toString(),
                messageSource.getMessage("time.utc", new Object[] {utcText}, displayLocale));
    }

    /**
     * 曜日と、どこの時刻かまで書いた日時(「2027年1月4日(月) 18:00(日本時間)」)。検索結果の説明文やAIの回答のように、
     * ブラウザで閲覧者の時刻に書き換えられない所で読み違えないようにするため。時間帯は言語ごとの文言(time.zone)で決め、
     * 使う国の時差が大きい英語・スペイン語はUTCにする。
     */
    public String zoned(Instant instant, Locale locale) {
        // 日本語は「1月4日月曜日 18:00」より「1月4日(月) 18:00」の方が読みやすいので、曜日と月の名前を短い方にする。
        String text = zonedText(instant, isJapanese(locale) ? "yMMMEdjm" : "yMMMMEEEEdjm", locale);
        Locale displayLocale = SupportedLanguages.displayLocale(locale);
        return messageSource.getMessage("time.zoned", new Object[] {text}, displayLocale);
    }

    /** 日付だけ(「1月4日」)。時間帯は zoned と同じ。 */
    public String zonedDay(Instant instant, Locale locale) {
        return zonedText(instant, "MMMd", locale);
    }

    /** zoned の時間帯が、その時刻でUTCより何分進んでいるか。閲覧者の時間帯と同じかをブラウザで比べるために渡す。 */
    public int zoneOffsetMinutes(Instant instant, Locale locale) {
        return zone(locale).getRules().getOffset(instant).getTotalSeconds() / 60;
    }

    private String zonedText(Instant instant, String skeleton, Locale locale) {
        DateFormat format = DateFormat.getInstanceForSkeleton(skeleton,
                ULocale.forLocale(SupportedLanguages.displayLocale(locale)));
        format.setTimeZone(TimeZone.getTimeZone(zone(locale).getId()));
        return format.format(Date.from(instant));
    }

    private ZoneId zone(Locale locale) {
        return ZoneId.of(messageSource.getMessage("time.zone", null, SupportedLanguages.displayLocale(locale)));
    }

    /** 残り時間(「5日21時間」)。1日を切ったら時間と分で書く。0の単位は書かない(「5日0時間」にしない)。 */
    public String remaining(Duration duration, Locale locale) {
        // 終わる直前に「0分」と出さない。
        long minutes = Math.max(1, duration.toMinutes());
        long hours = minutes / 60;
        Measure[] measures = (hours >= 24
                ? Stream.of(new Measure(hours / 24, MeasureUnit.DAY), new Measure(hours % 24, MeasureUnit.HOUR))
                : Stream.of(new Measure(hours, MeasureUnit.HOUR), new Measure(minutes % 60, MeasureUnit.MINUTE)))
                .filter(measure -> measure.getNumber().longValue() > 0)
                .toArray(Measure[]::new);
        String text = MeasureFormat.getInstance(ULocale.forLocale(SupportedLanguages.displayLocale(locale)),
                MeasureFormat.FormatWidth.WIDE).formatMeasures(measures);
        // ICUは日本語の数と単位の間にも空白を入れる(「5 日 21 時間」)。ほかの言語では、スマホ幅で数と単位の間で
        // 折り返さないよう、改行しない空白にする。
        return isJapanese(locale) ? text.replaceAll("\\s", "") : text.replaceAll("(?<=\\d)\\s", "\u00A0");
    }

    private static boolean isJapanese(Locale locale) {
        return Locale.JAPANESE.getLanguage().equals(locale.getLanguage());
    }
}
