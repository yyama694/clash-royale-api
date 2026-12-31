package com.example.clashroyaleapi.store;

import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.TrophyHistogram;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@link ClanSample} の保存先。1日1ファイル(日付.tsv)で、1行目が
 * 「見つけているクランの数 \t 調べたクランの数 \t 24時間以内 \t 30日以内 \t 7日以内の人数の2乗の合計」、
 * 2行目がメンバー全員、3行目がそのうち7日以内にゲームを開いた人の、0から100トロフィーごとの人数(カンマ区切り)。
 * その日の人数は後から数え直せないので消さない(1日約1KB)。
 */
public class ClanSampleStore {

    private static final String EXTENSION = ".tsv";

    private final Path dir;

    public ClanSampleStore(Path dir) {
        this.dir = dir;
    }

    /** 読めない形式のファイルは飛ばす。 */
    public List<ClanSample> readAll() throws IOException {
        List<ClanSample> samples = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return samples;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*" + EXTENSION)) {
            for (Path file : files) {
                try {
                    samples.add(read(file));
                } catch (DateTimeException | IllegalArgumentException | IndexOutOfBoundsException e) {
                    // 1日分が読めなくても、残りの日で割合は出せる。
                }
            }
        }
        return samples;
    }

    public void write(ClanSample sample) throws IOException {
        Files.createDirectories(dir);
        AtomicFiles.write(dir.resolve(sample.date() + EXTENSION), writer -> writer.write(String.join("\n",
                String.join("\t", String.valueOf(sample.knownClans()), String.valueOf(sample.clans()),
                        String.valueOf(sample.activeInDay()), String.valueOf(sample.activeInMonth()),
                        String.valueOf(sample.activeSquares())),
                join(sample.members()), join(sample.active())) + "\n"));
    }

    private static ClanSample read(Path file) throws IOException {
        String name = file.getFileName().toString();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        String[] totals = lines.get(0).split("\t");
        return new ClanSample(LocalDate.parse(name.substring(0, name.length() - EXTENSION.length())),
                Long.parseLong(totals[0]), Integer.parseInt(totals[1]), Long.parseLong(totals[2]),
                Long.parseLong(totals[3]), Long.parseLong(totals[4]), parse(lines.get(1)), parse(lines.get(2)));
    }

    private static String join(TrophyHistogram histogram) {
        return Arrays.stream(histogram.counts()).mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    private static TrophyHistogram parse(String line) {
        return TrophyHistogram.of(Arrays.stream(line.split(",")).mapToLong(Long::parseLong).toArray());
    }
}
