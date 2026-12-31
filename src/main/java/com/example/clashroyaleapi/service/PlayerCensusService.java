package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.PlayerCensus;
import com.example.clashroyaleapi.store.ClanSampleStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * トロフィーの分布とクラロワの人口。毎日の標本(ClanSamplerが数えてここに渡す)を持ち、直近の1週間分と、週ごとに合わせる。
 * 画面からは読むだけなので、差し替えは参照の付け替え1回で済ませる({@link CardUsageService} と同じ)。
 */
@Service
public class PlayerCensusService {

    private static final Logger log = LoggerFactory.getLogger(PlayerCensusService.class);

    /** 1日分だと「上位〇%」が±2ポイントほど揺れるので、1週間分を合わせる。 */
    private static final int DAYS = 7;

    private final ClanSampleStore store;
    private volatile Census census;

    /**
     * @param byDate 標本。日付の順
     * @param latest 直近の1週間分
     * @param weeks  月曜から日曜(UTC)まで。新しい順
     */
    private record Census(TreeMap<LocalDate, ClanSample> byDate, Optional<PlayerCensus> latest,
            List<PlayerCensus> weeks) {
    }

    @Autowired
    public PlayerCensusService(PlayerIndexProperties properties) {
        this(new ClanSampleStore(Path.of(properties.dir()).resolve("clan-samples")));
    }

    PlayerCensusService(ClanSampleStore store) {
        this.store = store;
        List<ClanSample> samples = List.of();
        try {
            samples = store.readAll();
        } catch (IOException e) {
            log.warn("could not read the clan samples: {}", e.toString());
        }
        census = count(samples);
    }

    /** 最後の標本の日(UTC)。まだ1つも無ければ空。 */
    public Optional<LocalDate> latestDate() {
        TreeMap<LocalDate, ClanSample> byDate = census.byDate();
        return byDate.isEmpty() ? Optional.empty() : Optional.of(byDate.lastKey());
    }

    /** 直近の1週間分。まだ1つも標本が無ければ空。 */
    public Optional<PlayerCensus> latest() {
        return census.latest();
    }

    /** 週ごと(月曜から日曜まで。UTC)。新しい順で、今の週は途中まで。 */
    public List<PlayerCensus> weeks() {
        return census.weeks();
    }

    public void publish(ClanSample sample) {
        TreeMap<LocalDate, ClanSample> byDate = new TreeMap<>(census.byDate());
        byDate.put(sample.date(), sample);
        census = count(byDate.values().stream().toList());
        try {
            store.write(sample);
        } catch (IOException e) {
            // 画面には新しい標本が出ているので、保存の失敗は次回の再起動まで影響しない。
            log.warn("could not save the clan sample: {}", e.toString());
        }
    }

    private static Census count(List<ClanSample> samples) {
        TreeMap<LocalDate, ClanSample> byDate = samples.stream()
                .collect(Collectors.toMap(ClanSample::date, sample -> sample, (first, second) -> second, TreeMap::new));
        Optional<PlayerCensus> latest = byDate.isEmpty() ? Optional.empty()
                : PlayerCensus.of(byDate.tailMap(byDate.lastKey().minusDays(DAYS), false).values());
        List<PlayerCensus> weeks = byDate.values().stream()
                .collect(Collectors.groupingBy(sample -> monday(sample.date()))).entrySet().stream()
                .sorted(Map.Entry.<LocalDate, List<ClanSample>>comparingByKey(Comparator.reverseOrder()))
                .flatMap(week -> PlayerCensus.of(week.getValue()).stream())
                .toList();
        return new Census(byDate, latest, weeks);
    }

    private static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
