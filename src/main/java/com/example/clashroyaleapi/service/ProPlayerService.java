package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.PlayerResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.CurrentDeck;
import com.example.clashroyaleapi.domain.ProPlayer;
import com.example.clashroyaleapi.store.ClasspathFiles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * プロ・クリエイターの一覧({@code pros/players.tsv})と、各人の今の順位・使用中のデッキ。
 * 1人につき公式APIをプロフィールと対戦履歴の2回呼ぶ。使用中のデッキはプロフィールの currentDeck だけでは
 * 対戦で使っているデッキと限らないため(CurrentDeck 参照)。
 * 全員分を取り直すと5秒ほどかかる(30人、2026-10-24にローカルで実測)ので、画面には直前に取った結果をすぐ返し、
 * 古くなっていたら裏で取り直す。起動の後でまだ1回も取れていない間も待たせず、「集計しています」と出す。
 */
@Service
public class ProPlayerService {

    private static final Logger log = LoggerFactory.getLogger(ProPlayerService.class);

    // 公式APIの応答のキャッシュ(2分)より長い。この画面の順位とデッキは分単位で新しい必要が薄く、
    // 取り直すたびに全員分(1人2回)を呼ぶので、人数を増やしても呼び出しが増えすぎないようにする(2026-11-09)。
    private static final Duration REFRESH_AFTER = Duration.ofMinutes(10);

    static final Comparator<Entry> ORDER = Comparator
            .comparing((Entry entry) -> !entry.available())
            .thenComparing(Entry::rank, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(entry -> entry.available() ? -entry.player().trophies() : 0);

    private final List<ProPlayer> players;
    private final Map<String, ProPlayer> byTag;
    private final PlayerService playerService;
    private final ParallelApiCalls parallelApiCalls;
    private final Clock clock;
    private final Executor refresher;
    private final AtomicReference<Snapshot> snapshot = new AtomicReference<>();
    private final AtomicBoolean refreshing = new AtomicBoolean();

    private record Snapshot(List<Entry> entries, Instant takenAt) {
    }

    @Autowired
    public ProPlayerService(PlayerService playerService, ParallelApiCalls parallelApiCalls) {
        this(ProPlayer.parse(ClasspathFiles.lines("pros/players.tsv")), playerService, parallelApiCalls,
                Clock.systemUTC(), task -> Thread.ofVirtual().start(task));
    }

    /** @param refresher 全員分の取得を走らせる先 */
    ProPlayerService(List<ProPlayer> players, PlayerService playerService, ParallelApiCalls parallelApiCalls,
            Clock clock, Executor refresher) {
        this.players = players;
        this.byTag = players.stream().collect(Collectors.toUnmodifiableMap(ProPlayer::tag, Function.identity()));
        this.playerService = playerService;
        this.parallelApiCalls = parallelApiCalls;
        this.clock = clock;
        this.refresher = refresher;
    }

    /** 一覧に載せている人なら、その人。プレイヤー情報画面で肩書きを出すのに使う。 */
    public Optional<ProPlayer> find(String tag) {
        return Optional.ofNullable(byTag.get(Tags.normalize(tag)));
    }

    /** 名前検索の検索語が活動名に当たる人。公式APIは呼ばない。 */
    public List<ProPlayer> findByName(String query) {
        return players.stream().filter(player -> player.matches(query)).toList();
    }

    /**
     * @param player 取得できなければ null
     * @param deck   使用中のデッキ。求められなければ null
     */
    public record Entry(ProPlayer pro, PlayerResponse player, CurrentDeck deck) {

        public boolean available() {
            return player != null;
        }

        /** 今シーズンのランク戦の世界順位。順位が無ければ null。 */
        public Integer rank() {
            return player == null ? null : player.currentRank();
        }
    }

    /**
     * 起動の後の1回目を、誰かが開く前に取っておく。起動の直後は、JVMが温まっておらずCPUが埋まっていて、どの画面も遅い
     * (空くまで2〜5分。2026-12-23〜2027-01-01の18回の再起動で実測)。さらに遅らせないよう、落ち着いてから始める。
     */
    @Scheduled(initialDelay = 5, timeUnit = TimeUnit.MINUTES)
    public void warmUp() {
        if (snapshot.get() == null) {
            refreshInBackground();
        }
    }

    /**
     * 全員の状態を、ランク戦の世界順位の順に。順位の無い人はトロフィーの多い順に後ろへ、取得できなかった人は最後に並べる。
     * 前の結果が{@link #REFRESH_AFTER}より古ければ、それを返しつつ裏で取り直す。
     *
     * @return 起動の後でまだ結果が無ければ空(裏で取りに行くので、しばらくして呼び直せば返る)
     */
    public Optional<List<Entry>> current() {
        Snapshot last = snapshot.get();
        if (last == null || Duration.between(last.takenAt(), clock.instant()).compareTo(REFRESH_AFTER) >= 0) {
            refreshInBackground();
        }
        return Optional.ofNullable(last).map(Snapshot::entries);
    }

    private void refreshInBackground() {
        if (!refreshing.compareAndSet(false, true)) {
            return;
        }
        refresher.execute(() -> {
            try {
                refresh();
            } catch (RuntimeException e) {
                log.warn("pro players refresh failed", e);
            } finally {
                refreshing.set(false);
            }
        });
    }

    /**
     * 取得できなかった人は、前の結果で取れていればそれを使う(一時的な失敗で、その人のデッキが消えないように)。
     */
    private void refresh() {
        long startedAt = System.nanoTime();
        List<Entry> fetched = parallelApiCalls.map(players, this::lookup);
        Snapshot last = snapshot.get();
        if (last == null) {
            long available = fetched.stream().filter(Entry::available).count();
            log.info("pro players: first fetch after startup got {} of {} in {} ms", available, players.size(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
            // 公式APIのメンテナンス中に起動したときなど。残すと、公式APIが戻ってから最初に開いた人に、全員「取得できませんでした」の一覧が出る。
            if (available == 0) {
                return;
            }
        }
        Map<String, Entry> previous = last == null ? Map.of() : last.entries().stream()
                .filter(Entry::available)
                .collect(Collectors.toMap(entry -> entry.pro().tag(), Function.identity()));
        List<Entry> entries = new ArrayList<>();
        for (Entry entry : fetched) {
            entries.add(entry.available() ? entry : previous.getOrDefault(entry.pro().tag(), entry));
        }
        entries.sort(ORDER);
        snapshot.set(new Snapshot(List.copyOf(entries), clock.instant()));
    }

    private Entry lookup(ProPlayer pro) {
        try {
            PlayerResponse player = playerService.findPlayer(pro.tag());
            // 対戦履歴が取れなくても、順位とプロフィールの currentDeck は出す。
            List<BattleLogEntry> battleLog;
            try {
                battleLog = playerService.findBattleLog(pro.tag());
            } catch (ClashRoyaleApiException e) {
                battleLog = List.of();
            }
            return new Entry(pro, player, playerService.currentDeckOf(player, battleLog).orElse(null));
        } catch (ClashRoyaleApiException e) {
            return new Entry(pro, null, null);
        }
    }
}
