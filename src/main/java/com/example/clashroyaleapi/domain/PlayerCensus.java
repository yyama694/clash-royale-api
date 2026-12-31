package com.example.clashroyaleapi.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 何日分かの標本({@link ClanSample})を合わせて、クランに入っている人全体に引き伸ばしたもの。
 * クランに入っていない人は数えられないので、人数は「少なくとも」の数になる。
 *
 * @param from       最初の標本の日(UTC)
 * @param to         最後の標本の日(UTC)
 * @param knownClans 見つけているクランの数。最後の標本のもの
 */
public record PlayerCensus(LocalDate from, LocalDate to, long knownClans, int clans, long activeInDay,
        long activeInMonth, long activeSquares, TrophyHistogram members, TrophyHistogram active) {

    // 1.96 は95%信頼区間に対応する。
    private static final double Z = 1.96;

    /** 標本が無いか、7日以内にゲームを開いた人が1人もいなければ空(割合も人数も出せないため)。 */
    public static Optional<PlayerCensus> of(Collection<ClanSample> samples) {
        List<ClanSample> sorted = samples.stream().sorted(Comparator.comparing(ClanSample::date)).toList();
        TrophyHistogram active = sum(sorted.stream().map(ClanSample::active).toList());
        if (active.total() == 0) {
            return Optional.empty();
        }
        return Optional.of(new PlayerCensus(sorted.getFirst().date(), sorted.getLast().date(),
                sorted.getLast().knownClans(),
                sorted.stream().mapToInt(ClanSample::clans).sum(),
                sorted.stream().mapToLong(ClanSample::activeInDay).sum(),
                sorted.stream().mapToLong(ClanSample::activeInMonth).sum(),
                sorted.stream().mapToLong(ClanSample::activeSquares).sum(),
                sum(sorted.stream().map(ClanSample::members).toList()), active));
    }

    private static TrophyHistogram sum(List<TrophyHistogram> histograms) {
        return histograms.stream().reduce(TrophyHistogram.EMPTY, TrophyHistogram::plus);
    }

    /** 7日以内にゲームを開いた人の数(推定)。 */
    public long activePlayers() {
        return extrapolate(active.total());
    }

    /** 24時間以内にゲームを開いた人の数(推定)。 */
    public long activePlayersInDay() {
        return extrapolate(activeInDay);
    }

    /** 30日以内にゲームを開いた人の数(推定)。 */
    public long activePlayersInMonth() {
        return extrapolate(activeInMonth);
    }

    private long extrapolate(long sampled) {
        return Math.round((double) knownClans * sampled / clans);
    }

    /**
     * {@link #activePlayers()} の誤差(95%の幅)。人ではなくクランを単位に選んでいて、同じクランの人は似ている
     * (遊ばないクランは全員遊ばない)ので、クランごとの人数のばらつきから出す。
     */
    public long activePlayersMargin() {
        double mean = (double) active.total() / clans;
        double variance = Math.max(0, (double) activeSquares / clans - mean * mean);
        return Math.round(knownClans * Z * Math.sqrt(variance / clans));
    }

    /** クランに入っている人のうち、7日以内にゲームを開いた人の割合(0〜1)。見つけたクランが増えても変わらないので、増減を見るのに使う。 */
    public double activeShare() {
        return (double) active.total() / members.total();
    }

    /** 7日以内にゲームを開いた人の中で、そのトロフィーが上位何%か(1〜100)。 */
    public int topPercent(int trophies) {
        return percent(active, trophies);
    }

    /** クランに入っている人全員の中で、そのトロフィーが上位何%か(1〜100)。 */
    public int topPercentOfMembers(int trophies) {
        return percent(members, trophies);
    }

    private static int percent(TrophyHistogram histogram, int trophies) {
        return Math.max(1, (int) Math.round(histogram.shareAtOrAbove(trophies) * 100));
    }
}
