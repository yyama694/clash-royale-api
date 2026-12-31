package com.example.clashroyaleapi.web;

import com.ibm.icu.text.DateIntervalFormat;
import com.ibm.icu.util.DateInterval;
import com.ibm.icu.util.TimeZone;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Locale;

/**
 * 文言に日付・月を入れるときにICUへ渡す値(引数は日時)。日付や月名の書き方は言語ごとにICUに書かせる。
 * サーバーのタイムゾーンで前後の日・月にずれないよう、UTCの日の正午・月の半ばにする。
 */
final class IcuDates {

    private IcuDates() {
    }

    static Date day(LocalDate day) {
        return Date.from(day.atTime(12, 0).toInstant(ZoneOffset.UTC));
    }

    /**
     * 期間。「2026年12月28日～31日」のように、同じ年・月は言語ごとの書き方で1度だけ書き、1日だけならその日だけにする。
     *
     * @param skeleton 日付に入れる項目(ICUのスケルトン。"yMMMd" など)
     */
    static String period(LocalDate from, LocalDate to, String skeleton, Locale locale) {
        DateIntervalFormat format = DateIntervalFormat.getInstance(skeleton, locale);
        format.setTimeZone(TimeZone.GMT_ZONE);
        return format.format(new DateInterval(day(from).getTime(), day(to).getTime()));
    }

    static Date month(YearMonth month) {
        return Date.from(month.atDay(15).atStartOfDay(ZoneOffset.UTC).toInstant());
    }
}
