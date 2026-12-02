package com.example.clashroyaleapi.web;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Date;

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

    static Date month(YearMonth month) {
        return Date.from(month.atDay(15).atStartOfDay(ZoneOffset.UTC).toInstant());
    }
}
