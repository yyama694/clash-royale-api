package com.example.clashroyaleapi.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** 日付・月ごとの画面(バランス調整・ランキングの動き・シーズンの最終順位)の、URLの日付の読み取りと前後の回。 */
final class DatedPages {

    private DatedPages() {
    }

    /** URLの 2026-11-30 の形。読めなければ404にする。 */
    static LocalDate day(String value) {
        return parse(value, LocalDate::parse);
    }

    /** URLの 2026-11 の形。読めなければ404にする。 */
    static YearMonth month(String value) {
        return parse(value, YearMonth::parse);
    }

    private static <T> T parse(String value, Function<String, T> parser) {
        try {
            return parser.apply(value);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /** @param newestFirst 新しい順の一覧。その中で current の1つ前(より古いもののうち最も新しいもの) */
    static <T extends Comparable<? super T>> Optional<T> previous(List<T> newestFirst, T current) {
        return newestFirst.stream().filter(other -> other.compareTo(current) < 0).findFirst();
    }

    /** @param newestFirst 新しい順の一覧。その中で current の1つ後(より新しいもののうち最も古いもの) */
    static <T extends Comparable<? super T>> Optional<T> next(List<T> newestFirst, T current) {
        return newestFirst.stream().filter(other -> other.compareTo(current) > 0).reduce((newer, older) -> older);
    }
}
