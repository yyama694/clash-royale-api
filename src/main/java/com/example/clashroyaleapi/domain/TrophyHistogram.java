package com.example.clashroyaleapi.domain;

import java.util.Arrays;

/** トロフィーごとの人数。100トロフィーごとに数え、誰だったかは持たない。 */
public final class TrophyHistogram {

    public static final int STEP = 100;
    /** 公式APIのトロフィーはここで止まる(その先のシーズンのトロフィーは返らない)ので、最後の刻みはちょうどこの人だけになる。 */
    public static final int MAX_TROPHIES = 14_000;

    public static final TrophyHistogram EMPTY = new TrophyHistogram(new long[MAX_TROPHIES / STEP + 1]);

    private final long[] counts;

    private TrophyHistogram(long[] counts) {
        this.counts = counts;
    }

    /** @param counts 0から100トロフィーごとの人数。足りない分は0人とみなす */
    public static TrophyHistogram of(long... counts) {
        return new TrophyHistogram(Arrays.copyOf(counts, EMPTY.counts.length));
    }

    /** 0から100トロフィーごとの人数。 */
    public long[] counts() {
        return counts.clone();
    }

    public TrophyHistogram plus(int trophies) {
        long[] sum = counts.clone();
        sum[bin(trophies)]++;
        return new TrophyHistogram(sum);
    }

    public TrophyHistogram plus(TrophyHistogram other) {
        long[] sum = counts.clone();
        Arrays.setAll(sum, i -> sum[i] + other.counts[i]);
        return new TrophyHistogram(sum);
    }

    public long total() {
        return Arrays.stream(counts).sum();
    }

    /** そのトロフィー以上の人の割合(0〜1)。刻みの途中のトロフィーは、刻みの中に均等にいるものとして分ける。 */
    public double shareAtOrAbove(int trophies) {
        int bin = bin(trophies);
        long above = Arrays.stream(counts, bin + 1, counts.length).sum();
        double inBin = bin == counts.length - 1 ? 1 : 1 - (Math.max(trophies, 0) % STEP) / (double) STEP;
        return (above + counts[bin] * inBin) / total();
    }

    private static int bin(int trophies) {
        return Math.clamp(trophies, 0, MAX_TROPHIES) / STEP;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TrophyHistogram other && Arrays.equals(counts, other.counts);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(counts);
    }

    @Override
    public String toString() {
        return "TrophyHistogram[total=" + total() + "]";
    }
}
