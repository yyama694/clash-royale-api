package com.example.clashroyaleapi.store;

import com.example.clashroyaleapi.domain.CardForm;
import com.example.clashroyaleapi.domain.TopBattle;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * {@link TopBattle} の保存先。対戦の日付(UTC)ごとに <dir>/<日付>.tsv の1ファイルで、1行が1戦
 * 「時刻(ISO形式) \t タグ \t カードID(カンマ区切り) \t クラウン数 \t 消費漏れ」の後に、もう1人の同じ4列。
 * 最後に、1人ずつの「形(カンマ区切り。対戦の evolutionLevel と同じ数で、0が通常) \t タワーユニットID」。
 * この4列は2027-01-01に足した。それより前の9列の行も読め、そのときは形が空、タワーユニットが null になる。
 * 対戦履歴は1人約30戦(上位勢で約1週間分)を返し、毎日の集計で同じ対戦が何度も取れるので、同じ対戦({@link TopBattle#key()})は1行にまとめる。
 * 公式APIは過去の対戦を後から返さないので、古い日のファイルも消さずに残す(1日約2MB)。
 */
public class TopBattleStore {

    private final Path dir;

    public TopBattleStore(Path dir) {
        this.dir = dir;
    }

    /** 対戦を日付ごとのファイルに足す。すでにある対戦は置き換える(前の形式の行に、形とタワーユニットが入る)。 */
    public void add(Collection<TopBattle> battles) throws IOException {
        Map<LocalDate, List<TopBattle>> byDay = new TreeMap<>();
        for (TopBattle battle : battles) {
            byDay.computeIfAbsent(dayOf(battle.time()), day -> new ArrayList<>()).add(battle);
        }
        Files.createDirectories(dir);
        for (Map.Entry<LocalDate, List<TopBattle>> entry : byDay.entrySet()) {
            Path file = fileOf(entry.getKey());
            Map<String, TopBattle> merged = new LinkedHashMap<>();
            for (TopBattle battle : read(file)) {
                merged.put(battle.key(), battle);
            }
            for (TopBattle battle : entry.getValue()) {
                merged.put(battle.key(), battle);
            }
            write(file, merged.values().stream().sorted(Comparator.comparing(TopBattle::time)).toList());
        }
    }

    /** その時刻以降の対戦。ファイルが無ければ空。 */
    public List<TopBattle> readSince(Instant since) throws IOException {
        if (!Files.exists(dir)) {
            return List.of();
        }
        LocalDate firstDay = dayOf(since);
        List<Path> files;
        try (Stream<Path> listed = Files.list(dir)) {
            files = listed.filter(file -> dayOfFile(file) != null && !dayOfFile(file).isBefore(firstDay))
                    .sorted()
                    .toList();
        }
        List<TopBattle> battles = new ArrayList<>();
        for (Path file : files) {
            read(file).stream().filter(battle -> !battle.time().isBefore(since)).forEach(battles::add);
        }
        return battles;
    }

    /** その日(UTC)の対戦。ファイルが無ければ空。 */
    public List<TopBattle> readDay(LocalDate day) throws IOException {
        return read(fileOf(day));
    }

    private Path fileOf(LocalDate day) {
        return dir.resolve(day + ".tsv");
    }

    private static LocalDate dayOfFile(Path file) {
        String name = file.getFileName().toString();
        if (!name.endsWith(".tsv")) {
            return null;
        }
        try {
            return LocalDate.parse(name.substring(0, name.length() - ".tsv".length()));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate dayOf(Instant time) {
        return LocalDate.ofInstant(time, ZoneOffset.UTC);
    }

    /** 読めない行は飛ばす(1行の破損で、その日の全部を失わないため)。 */
    private static List<TopBattle> read(Path file) throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        List<TopBattle> battles = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    battles.add(parse(line));
                } catch (DateTimeException | IllegalArgumentException | IndexOutOfBoundsException ignored) {
                }
            }
        }
        return battles;
    }

    private static void write(Path file, List<TopBattle> battles) throws IOException {
        AtomicFiles.write(file, writer -> {
            for (TopBattle battle : battles) {
                writer.write(battle.time().toString());
                writer.write('\t');
                writer.write(format(battle.first()));
                writer.write('\t');
                writer.write(format(battle.second()));
                writer.write('\t');
                writer.write(formatForms(battle.first()));
                writer.write('\t');
                writer.write(formatForms(battle.second()));
                writer.write('\n');
            }
        });
    }

    private static String format(TopBattle.Side side) {
        return String.join("\t", side.tag(),
                String.join(",", side.cardIds().stream().map(String::valueOf).toList()),
                String.valueOf(side.crowns()), String.valueOf(side.elixirLeaked()));
    }

    private static String formatForms(TopBattle.Side side) {
        return String.join(",", side.forms().stream().map(form -> String.valueOf(form.battleLevel())).toList())
                + "\t" + (side.towerTroopId() == null ? "" : side.towerTroopId());
    }

    private static TopBattle parse(String line) {
        String[] columns = line.split("\t", -1);
        return new TopBattle(Instant.parse(columns[0]), parseSide(columns, 1, 9), parseSide(columns, 5, 11));
    }

    private static TopBattle.Side parseSide(String[] columns, int start, int formsAt) {
        String tag = columns[start];
        List<Integer> cards = parseInts(columns[start + 1]).toList();
        int crowns = Integer.parseInt(columns[start + 2]);
        double leaked = Double.parseDouble(columns[start + 3]);
        if (columns.length <= formsAt + 1) {
            return new TopBattle.Side(tag, cards, crowns, leaked);
        }
        return new TopBattle.Side(tag, cards, crowns, leaked,
                parseInts(columns[formsAt]).map(CardForm::ofBattle).toList(),
                columns[formsAt + 1].isBlank() ? null : Integer.valueOf(columns[formsAt + 1]));
    }

    private static Stream<Integer> parseInts(String column) {
        return Arrays.stream(column.split(",")).filter(value -> !value.isBlank()).map(Integer::valueOf);
    }
}
