package com.example.clashroyaleapi.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 1回分のバランス調整(公式のリリースノートの内容)。中身は {@code balance/changes.tsv} に手で写す。
 *
 * @param date               実施日(UTC)。暫定版では予定の日
 * @param tentative          確定前の暫定版(公式クリエイターが公開する開発中の内容)。最終版が出たら公式の内容に差し替える
 * @param plannedDate        暫定版で載せていた予定の日。実施日がそこからずれたときだけ入る(無ければ null)。
 *                           Xや検索結果に出ている予定の日のURLから、実施日のURLへ転送するために使う
 * @param sourceUrl          公式の記事(英語版)。暫定版では英語で出した公式クリエイターの記事
 * @param localizedSourceUrls 公式の記事の各言語版(言語コード → URL)
 * @param changes            公式の記事の順(弱体化→強化→調整→不具合の修正)
 */
public record BalanceUpdate(LocalDate date, boolean tentative, LocalDate plannedDate, String sourceUrl,
        Map<String, String> localizedSourceUrls, List<Change> changes) {

    /** その言語の公式の記事。無ければ空(英語版へのリンクを出す)。 */
    public Optional<String> localizedSourceUrl(Locale locale) {
        return Optional.ofNullable(localizedSourceUrls.get(locale.getLanguage()));
    }

    /** 並び順は公式の記事の見出しの順。 */
    public enum Kind {
        NERF, BUFF, REWORK, FIX;

        public String code() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param card    公式APIの英語のカード名
     * @param stat    項目(messages の balance.stat.&lt;項目&gt;)
     * @param before  変更前の値。数値の無い変更(「出現時の広がりを狭める」など)は null。末尾の s は秒(1m33s は分と秒)、tiles はマス。
     *                TID_ で始まる値(移動速度の TID_SPEED_2 など)は数ではなくゲームの言葉
     * @param percent 公式の記事の変化率。記事に無ければ null
     */
    public record Change(String card, CardForm form, Kind kind, String stat, String before, String after,
            Integer percent) {

        public boolean hasValues() {
            return before != null;
        }
    }

    /** 同じカード・同じ形の変更をまとめたもの(1枚のカードに項目が2つ以上あることがある)。 */
    public record CardChanges(String card, CardForm form, Kind kind, List<Change> changes) {
    }

    /** 種類ごと(公式の見出しの順)に、カード・形ごとにまとめる。カードの順は記事の順のまま。 */
    public List<CardChanges> byCard() {
        List<CardChanges> grouped = new ArrayList<>();
        changes.stream()
                .sorted(Comparator.comparing(Change::kind))
                .forEach(change -> {
                    CardChanges last = grouped.isEmpty() ? null : grouped.getLast();
                    if (last != null && last.card().equals(change.card()) && last.form() == change.form()
                            && last.kind() == change.kind()) {
                        last.changes().add(change);
                    } else {
                        grouped.add(new CardChanges(change.card(), change.form(), change.kind(),
                                new ArrayList<>(List.of(change))));
                    }
                });
        return grouped.stream()
                .map(group -> new CardChanges(group.card(), group.form(), group.kind(), List.copyOf(group.changes())))
                .toList();
    }

    public boolean touches(String card) {
        return changes.stream().anyMatch(change -> change.card().equals(card));
    }

    /**
     * {@code balance/changes.tsv} の行を読む。新しい調整から順に返す。暫定版は {@code update} の代わりに {@code tentative} で始める。
     * {@code update} の行の最後の {@code planned=<予定の日>} は、暫定版の予定の日から実施日がずれたときに書く。
     * 書式が崩れた行は、気付かずに公開しないよう起動時に失敗させる。
     */
    public static List<BalanceUpdate> parse(List<String> lines) {
        List<BalanceUpdate> updates = new ArrayList<>();
        LocalDate date = null;
        boolean tentative = false;
        LocalDate plannedDate = null;
        String url = null;
        Map<String, String> localizedUrls = new LinkedHashMap<>();
        List<Change> changes = new ArrayList<>();
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t", -1);
            switch (f[0]) {
                case "update", "tentative" -> {
                    if (date != null) {
                        updates.add(new BalanceUpdate(date, tentative, plannedDate, url, Map.copyOf(localizedUrls),
                                List.copyOf(changes)));
                    }
                    require(f.length >= 3, line);
                    date = LocalDate.parse(f[1]);
                    tentative = f[0].equals("tentative");
                    plannedDate = null;
                    url = f[2];
                    localizedUrls = new LinkedHashMap<>();
                    for (int i = 3; i < f.length; i++) {
                        String[] keyValue = f[i].split("=", 2);
                        require(keyValue.length == 2, line);
                        if (keyValue[0].equals("planned")) {
                            plannedDate = LocalDate.parse(keyValue[1]);
                            require(!tentative && !plannedDate.equals(date), line);
                        } else {
                            require(keyValue[0].matches("[a-z]{2}"), line);
                            localizedUrls.put(keyValue[0], keyValue[1]);
                        }
                    }
                    changes = new ArrayList<>();
                }
                case "change" -> {
                    require(date != null && (f.length == 5 || f.length == 7 || f.length == 8), line);
                    boolean values = f.length > 5;
                    changes.add(new Change(f[1], CardForm.valueOf(f[2].toUpperCase(Locale.ROOT)),
                            Kind.valueOf(f[3].toUpperCase(Locale.ROOT)), f[4],
                            values ? f[5] : null, values ? f[6] : null,
                            f.length == 8 ? Integer.valueOf(f[7]) : null));
                }
                default -> require(false, line);
            }
        }
        if (date != null) {
            updates.add(new BalanceUpdate(date, tentative, plannedDate, url, Map.copyOf(localizedUrls),
                    List.copyOf(changes)));
        }
        updates.sort(Comparator.comparing(BalanceUpdate::date).reversed());
        return List.copyOf(updates);
    }

    private static void require(boolean ok, String line) {
        if (!ok) {
            throw new IllegalArgumentException("malformed balance change line: " + line);
        }
    }
}
