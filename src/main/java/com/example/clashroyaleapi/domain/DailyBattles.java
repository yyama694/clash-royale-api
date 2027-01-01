package com.example.clashroyaleapi.domain;

import com.example.clashroyaleapi.client.ApiTimestamp;
import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.BattleLogEntry;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * プレイヤー情報画面の「日ごとの記録」と、2人を見比べる画面の「今日の対戦」の材料になる、1戦ごとの結果。日ごとの合計はブラウザが出す。
 * 日の区切りは閲覧者の時刻で決まり、公式APIがもう返さない対戦の分はブラウザ(localStorage)にしか残っていないため。
 * 数える対戦は戦績サマリーと同じ(BattleExclusion を除く)。
 *
 * @param logFrom  対戦履歴に残っている一番古い対戦の時刻(数えない対戦も含む)。これより後の対戦は、すべて履歴にある
 * @param playedTo 本人が戦った一番新しい対戦の時刻(フレンドバトルも含む)。次に開いたときは、これより後の対戦だけを足す。
 *                 船の防衛は本人の対戦の最中にも起きるので含めない(まだ履歴に無い対戦より後の時刻になりうるため)
 * @param battles  数える対戦。古い順
 */
public record DailyBattles(Instant logFrom, Instant playedTo, List<Battle> battles) {

    /** @param change トロフィーかレーティングの増減。無ければ null */
    public record Battle(Instant at, BattleResult result, TrophyChange change) {
    }

    /** 本人が戦った対戦が履歴に1つも無ければ空。 */
    public static Optional<DailyBattles> from(List<BattleLogEntry> battleLog, String playerTag) {
        List<Timed> timed = battleLog.stream()
                .filter(BattleResult::hasBothSides)
                .flatMap(battle -> ApiTimestamp.parse(battle.battleTime()).map(at -> new Timed(at, battle)).stream())
                .sorted(Comparator.comparing(Timed::at))
                .toList();
        List<Timed> played = timed.stream()
                .filter(t -> BattleExclusion.of(t.battle()).orElse(null) != BattleExclusion.BOAT_DEFENSE)
                .toList();
        if (played.isEmpty()) {
            return Optional.empty();
        }
        List<Battle> counted = played.stream()
                .filter(t -> BattleExclusion.of(t.battle()).isEmpty())
                .map(t -> new Battle(t.at(), BattleResult.of(t.battle()), changeOf(t.battle(), playerTag)))
                .toList();
        return Optional.of(new DailyBattles(timed.getFirst().at(), played.getLast().at(), counted));
    }

    private record Timed(Instant at, BattleLogEntry battle) {
    }

    private static TrophyChange changeOf(BattleLogEntry battle, String playerTag) {
        return battle.team().stream()
                .filter(p -> Tags.normalize(p.tag()).equals(Tags.normalize(playerTag)))
                .findFirst()
                .flatMap(p -> TrophyChange.of(battle.type(), p.trophyChange(), battle.leagueNumber()))
                .orElse(null);
    }
}
