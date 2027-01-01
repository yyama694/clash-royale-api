package com.example.clashroyaleapi.domain;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 世界上位どうしのランク戦({@link TopBattle})から数えた、デッキごとの勝率(デッキの勝率画面)。
 * 8枚が同じなら同じデッキとし、並び順・形(進化・ヒーロー)・タワーユニットは区別しない(人気のデッキ画面と同じ)。
 *
 * 上位の人は勝ってランキングに入った人なので、上位の人の側だけを数えると勝率が高く出る
 * (2026-10-18の上位1000人では、本人の側の勝率が60.5%)。両者とも上位の人の対戦を両者の側から数えると、
 * 1戦ごとに勝ちと負けが1つずつ入り、全体の勝率はちょうど50%になる。同じデッキどうしの対戦は勝率に効かないので数えない。
 *
 * @param finishedSeason 前のシーズンの最終順位の上位で集めたときのシーズン。今シーズンのランキングで集めたときは null
 * @param battles        数えた対戦の数(同じデッキどうしの対戦を除く)
 * @param decks          数えたすべてのデッキ。画面に出すのは {@link #ranked()} の条件を満たすものだけ
 */
public record DeckWinRates(Instant collectedAt, YearMonth finishedSeason, int battles, List<DeckRecord> decks) {

    /*
     * 2026-10-18の上位1000人(今シーズンの両者とも上位の対戦11,750戦)で、この条件を満たすデッキは30種類だった。
     * 使う人が少ないデッキは1人の対戦が6〜8割を占め、勝率70〜79%で上位に来ていた(その人の腕の勝率になる)。
     */
    public static final int MIN_BATTLES = 50;
    public static final int MIN_PLAYERS = 10;
    public static final int MAX_PLAYER_SHARE_PERCENT = 30;

    /**
     * どのデッキの勝敗にも足す、勝ちと負けの数(戦数の少ないデッキほど50%に近づく)。
     * 足さずに勝率の高い順に並べると、たまたま勝ち越したデッキが上に来る。2026年12月の9回の時点で、上位10のデッキの
     * 画面の勝率とその後の4日間の勝率を比べると、足さないと平均4.7ポイント高く、足すと1.7ポイントまで減った。
     */
    public static final int ADDED_WINS = 100;

    /**
     * 画面に出す並び順・形・タワーユニット・最上位の人は、そのデッキを使った人のうち最上位の人のもの({@link Use#PREFERRED})。
     *
     * @param forms            形の分からない対戦しか無ければ空
     * @param towerTroopId     分からなければ null
     * @param top              使った人が、最新の集計の上位の人の中に1人もいなければ null
     * @param wins             引き分けは勝ちに数えない(分母には入れる。プレイヤー情報画面の勝率と同じ)
     * @param maxPlayerBattles 1人で最も多く使った人の対戦数
     */
    public record DeckRecord(List<Integer> cardIds, List<CardForm> forms, Integer towerTroopId, TopPlayer top,
                             int battles, int wins, int players, int maxPlayerBattles) {

        public int estimatedWinRatePercent() {
            return (int) Math.round(100 * estimatedWinRate());
        }

        double estimatedWinRate() {
            return (double) (wins + ADDED_WINS) / (battles + 2 * ADDED_WINS);
        }

        public CardForm formAt(int index) {
            return index < forms.size() ? forms.get(index) : CardForm.NORMAL;
        }

        boolean listed() {
            return battles >= MIN_BATTLES && players >= MIN_PLAYERS
                    && maxPlayerBattles * 100 <= battles * MAX_PLAYER_SHARE_PERCENT;
        }
    }

    public record TopPlayer(String tag, String name, int rank) {
    }

    /**
     * @param topDecks 最新のデッキ集計。上位の人の名前・順位と、今使っているデッキの形・タワーユニットに使う
     */
    public static DeckWinRates of(TopDecks topDecks, Collection<TopBattle> topBattles) {
        Map<String, TopPlayer> topPlayers = topDecks.decks().stream()
                .filter(deck -> deck.player() != null)
                .collect(Collectors.toMap(deck -> deck.player().tag(), deck -> new TopPlayer(deck.player().tag(),
                        deck.player().name(), deck.player().rank()), (first, second) -> first));
        Map<Set<Integer>, DeckCount> counts = new HashMap<>();
        int counted = 0;
        for (TopBattle battle : topBattles) {
            Set<Integer> first = Set.copyOf(battle.first().cardIds());
            Set<Integer> second = Set.copyOf(battle.second().cardIds());
            if (first.equals(second)) {
                continue;
            }
            counted++;
            TopBattle.Side winner = battle.winner().orElse(null);
            counts.computeIfAbsent(first, deck -> new DeckCount())
                    .add(battle.time(), battle.first(), battle.first() == winner, topPlayers);
            counts.computeIfAbsent(second, deck -> new DeckCount())
                    .add(battle.time(), battle.second(), battle.second() == winner, topPlayers);
        }
        for (TopDecks.SampledDeck deck : topDecks.decks()) {
            DeckCount count = counts.get(Set.copyOf(deck.cardIds()));
            if (count != null && deck.player() != null) {
                count.show(new Use(topPlayers.get(deck.player().tag()), topDecks.collectedAt(), deck.cardIds(),
                        deck.player().forms(), deck.towerTroopId()));
            }
        }
        return new DeckWinRates(topDecks.collectedAt(), topDecks.finishedSeason(), counted,
                counts.values().stream().map(DeckCount::toRecord).toList());
    }

    /** 画面に出すデッキを、勝率の目安の高い順に。同じなら対戦の多い順。 */
    public List<DeckRecord> ranked() {
        return decks.stream()
                .filter(DeckRecord::listed)
                .sorted(Comparator.comparingDouble(DeckRecord::estimatedWinRate).reversed()
                        .thenComparing(Comparator.comparingInt(DeckRecord::battles).reversed()))
                .toList();
    }

    /** ある人がそのデッキを使った1回。player は、最新の集計の上位にいない人なら null。 */
    private record Use(TopPlayer player, Instant time, List<Integer> cardIds, List<CardForm> forms,
                       Integer towerTroopId) {

        /** 形の分かるもの、順位の高い人、新しいものの順に優先する。 */
        static final Comparator<Use> PREFERRED = Comparator.comparing((Use use) -> use.forms().isEmpty())
                .thenComparingInt(use -> use.player() == null ? Integer.MAX_VALUE : use.player().rank())
                .thenComparing(Use::time, Comparator.reverseOrder());
    }

    private static final class DeckCount {

        private final Map<String, Integer> battlesByPlayer = new HashMap<>();
        private int battles;
        private int wins;
        private Use shown;

        void add(Instant time, TopBattle.Side side, boolean won, Map<String, TopPlayer> topPlayers) {
            battles++;
            if (won) {
                wins++;
            }
            battlesByPlayer.merge(side.tag(), 1, Integer::sum);
            show(new Use(topPlayers.get(side.tag()), time, side.cardIds(), side.forms(), side.towerTroopId()));
        }

        void show(Use use) {
            if (shown == null || Use.PREFERRED.compare(use, shown) < 0) {
                shown = use;
            }
        }

        DeckRecord toRecord() {
            int maxPlayerBattles = battlesByPlayer.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            return new DeckRecord(shown.cardIds(), shown.forms(), shown.towerTroopId(), shown.player(), battles, wins,
                    battlesByPlayer.size(), maxPlayerBattles);
        }
    }
}
