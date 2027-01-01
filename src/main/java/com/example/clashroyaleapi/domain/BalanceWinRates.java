package com.example.clashroyaleapi.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * バランス調整1回分の、対象カードの勝率の前後。世界上位どうしのランク戦({@link TopBattle})のうち、そのカードが
 * 片方のデッキだけに入っていた対戦を、入っていた側から数える(引き分けは数えない。{@link CardMatchups} と同じ)。
 * 形(進化・ヒーロー)は区別しない(2027-01-01までに集めた対戦には、形の記録が無いため)。
 */
public final class BalanceWinRates {

    public static final BalanceWinRates NONE = new BalanceWinRates(Map.of());

    /** 調整の前と後で、それぞれ何日分を数えるか。 */
    public static final int DAYS = 7;
    /** 前と後のどちらかがこれに満たないカードは出さない(人数が少ないと、数人の腕の勝率になる)。 */
    static final int MIN_BATTLES = 100;
    static final int MIN_PLAYERS = 10;

    private final Map<Integer, Change> byCard;

    private BalanceWinRates(Map<Integer, Change> byCard) {
        this.byCard = byCard;
    }

    /** 対戦が足りないカードと、まだ後の対戦が無いカードは空。 */
    public Optional<Change> of(int cardId) {
        return Optional.ofNullable(byCard.get(cardId));
    }

    public boolean isEmpty() {
        return byCard.isEmpty();
    }

    /** 勝率を数える期間(UTCの日付。両端を含む)。 */
    public record Period(LocalDate first, LocalDate last) {

        boolean contains(LocalDate day) {
            return !day.isBefore(first) && !day.isAfter(last);
        }
    }

    /** あるカードの、調整の前と後の期間。 */
    public record Periods(Period before, Period after) {

        /**
         * 実施の時刻は公式の記事に無いので、実施日は前にも後にも入れない。
         * 同じカードがすぐにまた変わったときは、その影響が混ざらないよう、ほかの調整の日の手前で止める。
         *
         * @param previous そのカードの1つ前の調整の日。無ければ null
         * @param next     そのカードの1つ後の調整の日。無ければ null
         */
        public static Periods of(LocalDate date, LocalDate previous, LocalDate next) {
            LocalDate first = date.minusDays(DAYS);
            LocalDate last = date.plusDays(DAYS);
            return new Periods(
                    new Period(previous == null || previous.isBefore(first) ? first : previous.plusDays(1),
                            date.minusDays(1)),
                    new Period(date.plusDays(1), next == null || next.isAfter(last) ? last : next.minusDays(1)));
        }
    }

    /**
     * 片方の期間の勝率。
     *
     * @param days     数えた日数。後の期間の途中なら、対戦のある最後の日まで
     * @param percent  勝率(%)
     * @param variance percent の誤差の分散。同じ人の対戦は似た結果になりやすいので、対戦ごとではなく人ごとのばらつきから求める。
     *                 対戦ごとに求めると、調整の無かった週どうしの比べでも、約1割のカードが「はっきり変わった」になる
     *                 (2026年11〜12月の5組で確認。人ごとなら約5%で、見込みどおり)
     */
    public record Rate(int days, int battles, int players, double percent, double variance) {
    }

    public record Change(Rate before, Rate after) {

        /** 画面の数字と合うよう、小数1桁にしてから引く。 */
        public double delta() {
            return BalanceUsage.oneDecimal(BalanceUsage.oneDecimal(after.percent())
                    - BalanceUsage.oneDecimal(before.percent()));
        }

        /** たまたまでは出にくい大きさの差(95%信頼区間の外)か。 */
        public boolean clear() {
            return Math.abs(after.percent() - before.percent()) > 1.96 * Math.sqrt(before.variance() + after.variance());
        }
    }

    /** 1日分ずつ対戦を受け取って数える(約2週間分を一度にメモリに載せないため)。 */
    public static final class Tally {

        private final Map<Integer, Periods> periodsByCard;
        private final Map<Integer, Count> before = new HashMap<>();
        private final Map<Integer, Count> after = new HashMap<>();
        private LocalDate lastDay = LocalDate.MIN;

        /** @param periodsByCard カードID(タワーユニットも)ごとの期間 */
        public Tally(Map<Integer, Periods> periodsByCard) {
            this.periodsByCard = Map.copyOf(periodsByCard);
        }

        public void add(LocalDate day, Collection<TopBattle> battles) {
            if (!battles.isEmpty() && day.isAfter(lastDay)) {
                lastDay = day;
            }
            periodsByCard.forEach((card, periods) -> {
                if (periods.before().contains(day)) {
                    before.computeIfAbsent(card, id -> new Count()).add(card, battles);
                } else if (periods.after().contains(day)) {
                    after.computeIfAbsent(card, id -> new Count()).add(card, battles);
                }
            });
        }

        public BalanceWinRates result() {
            Map<Integer, Change> byCard = new HashMap<>();
            periodsByCard.forEach((card, periods) -> {
                Count beforeCount = before.get(card);
                Count afterCount = after.get(card);
                if (beforeCount != null && beforeCount.enough() && afterCount != null && afterCount.enough()) {
                    byCard.put(card, new Change(beforeCount.rate(periods.before(), lastDay),
                            afterCount.rate(periods.after(), lastDay)));
                }
            });
            return new BalanceWinRates(Map.copyOf(byCard));
        }
    }

    private static final class Count {

        // タグ → [対戦数, 勝った数]
        private final Map<String, int[]> byPlayer = new HashMap<>();
        private int battles;
        private int wins;

        void add(int card, Collection<TopBattle> topBattles) {
            for (TopBattle battle : topBattles) {
                boolean inFirst = battle.first().contains(card);
                if (inFirst == battle.second().contains(card) || battle.winner().isEmpty()) {
                    continue;
                }
                TopBattle.Side side = inFirst ? battle.first() : battle.second();
                int[] player = byPlayer.computeIfAbsent(side.tag(), tag -> new int[2]);
                battles++;
                player[0]++;
                if (battle.winner().get() == side) {
                    wins++;
                    player[1]++;
                }
            }
        }

        boolean enough() {
            return battles >= MIN_BATTLES && byPlayer.size() >= MIN_PLAYERS;
        }

        Rate rate(Period period, LocalDate lastDay) {
            LocalDate last = period.last().isAfter(lastDay) ? lastDay : period.last();
            double rate = (double) wins / battles;
            double squares = byPlayer.values().stream()
                    .mapToDouble(player -> Math.pow(player[1] - rate * player[0], 2))
                    .sum();
            int players = byPlayer.size();
            double variance = squares / ((double) battles * battles) * players / (players - 1);
            return new Rate((int) ChronoUnit.DAYS.between(period.first(), last) + 1, battles, players, 100 * rate,
                    100 * 100 * variance);
        }
    }
}
