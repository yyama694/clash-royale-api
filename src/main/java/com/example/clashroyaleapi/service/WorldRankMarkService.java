package com.example.clashroyaleapi.service;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.BattleLogEntry;
import com.example.clashroyaleapi.client.dto.PlayerRankingResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.FinalRankIndex;
import com.example.clashroyaleapi.domain.WorldRankMark;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 対戦相手の名前の横に出す「世界の上位1000人に入ったことがある」印(PV向上74)。
 * 今シーズンはランキングの記録(15分ごと)の最高順位を、それが無い人は終わったシーズンの最終順位(2022年10月から)の最高を出す。
 * <p>
 * 過去の最終順位は、約50シーズン分を公式APIから読んでメモリに索引を作る。画面を開くたびには公式APIを呼ばない。
 * 索引は起動の数分後に裏で作り(1シーズン=1回の呼び出しで、間を空ける)、以後は1時間ごとに、まだ無いシーズン
 * (新しく終わったものと、前に取れなかったもの)だけを足す。作り終わるまでは過去の印は出ない。
 * ディスクには残さない(起動のたびに作り直す。約2分で、公式APIの呼び出しは約50回)。
 * ほかの定期処理が使う共通のスレッド(1本。巡回や索引の整理で長く埋まる)には載せず、専用のスレッドで動かす。
 */
@Service
public class WorldRankMarkService implements InitializingBean, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(WorldRankMarkService.class);

    private static final Duration FIRST_DELAY = Duration.ofMinutes(3);
    private static final Duration REFRESH_INTERVAL = Duration.ofHours(1);
    /** 公式APIの制限値は分からないので、続けて呼ばない。 */
    private static final Duration PAUSE_BETWEEN_SEASONS = Duration.ofSeconds(2);

    private final RankingService rankingService;
    private final RankingHistoryService historyService;
    private final ClashRoyaleApiClient apiClient;
    private final Duration pause;
    // スケジューラーはBeanにしない(TaskSchedulerのBeanがあると、@Scheduledの既定のスケジューラーとして使われてしまう)。
    private final ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();

    private volatile FinalRankIndex pastSeasons = FinalRankIndex.EMPTY;

    @Autowired
    public WorldRankMarkService(RankingService rankingService, RankingHistoryService historyService,
            ClashRoyaleApiClient apiClient) {
        this(rankingService, historyService, apiClient, PAUSE_BETWEEN_SEASONS);
    }

    WorldRankMarkService(RankingService rankingService, RankingHistoryService historyService,
            ClashRoyaleApiClient apiClient, Duration pause) {
        this.rankingService = rankingService;
        this.historyService = historyService;
        this.apiClient = apiClient;
        this.pause = pause;
    }

    @Override
    public void afterPropertiesSet() {
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("world-rank-marks-");
        scheduler.initialize();
        scheduler.scheduleWithFixedDelay(this::refreshPastSeasons, Instant.now().plus(FIRST_DELAY), REFRESH_INTERVAL);
    }

    @Override
    public void destroy() {
        scheduler.shutdown();
    }

    /** 対戦履歴の対戦相手の印(プレイヤー情報画面)。 */
    public Map<String, WorldRankMark> marksOfOpponents(List<BattleLogEntry> battleLog) {
        return marksOf(battleLog.stream()
                .filter(battle -> battle.opponent() != null)
                .flatMap(battle -> battle.opponent().stream())
                .map(BattleLogEntry.Participant::tag)
                .toList());
    }

    /** 1つの対戦の両側の印(対戦詳細画面)。 */
    public Map<String, WorldRankMark> marksOf(BattleLogEntry battle) {
        return marksOf(Stream.of(battle.team(), battle.opponent())
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(BattleLogEntry.Participant::tag)
                .toList());
    }

    /** 1人の印。世界の上位1000人に入ったと分からなければ空。 */
    public Optional<WorldRankMark> markOf(String tag) {
        return marksOf(List.of(tag)).values().stream().findFirst();
    }

    /** タグ(書き方は問わない)ごとの印。キーは正規化したタグで、世界の上位1000人に入ったと分からない人は入れない。 */
    public Map<String, WorldRankMark> marksOf(Collection<String> tags) {
        Map<String, Integer> thisSeason = historyService.seasonBestRanks();
        FinalRankIndex past = pastSeasons;
        Map<String, WorldRankMark> marks = new HashMap<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
            String normalized = Tags.normalize(tag);
            Integer rank = thisSeason.get(normalized);
            if (rank != null) {
                marks.put(normalized, new WorldRankMark(rank, null));
            } else {
                past.best(normalized).ifPresent(best ->
                        marks.put(normalized, new WorldRankMark(best.rank(), best.season())));
            }
        }
        return marks;
    }

    /** まだ索引に無い終わったシーズンを読んで足す。取れなかったシーズンは、次の回にまた読む。 */
    void refreshPastSeasons() {
        List<YearMonth> seasons;
        try {
            seasons = rankingService.finishedSeasons();
        } catch (ClashRoyaleApiException e) {
            log.warn("world rank marks: could not list the finished seasons: {}", e.toString());
            return;
        }
        FinalRankIndex current = pastSeasons;
        Map<YearMonth, List<FinalRankIndex.Standing>> fetched = new LinkedHashMap<>();
        for (YearMonth season : seasons) {
            if (current.contains(season)) {
                continue;
            }
            try {
                List<PlayerRankingResponse.RankedPlayer> players = apiClient.getFinishedSeasonPathOfLegendRankingsUncached(
                        season.toString(), RankingService.MAX_PLAYER_RANKING_SIZE);
                // 終わった直後は空が返ることがある。空は取り込み済みにせず、次の回に読み直す。
                if (!players.isEmpty()) {
                    fetched.put(season, players.stream()
                            .map(player -> new FinalRankIndex.Standing(player.tag(), player.rank()))
                            .toList());
                }
            } catch (ClashRoyaleApiException e) {
                log.warn("world rank marks: skipped the {} season: {}", season, e.toString());
            }
            try {
                Thread.sleep(pause);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        if (!fetched.isEmpty()) {
            pastSeasons = current.with(fetched);
            log.info("world rank marks: added {} seasons ({} seasons, {} players in all)", fetched.size(),
                    pastSeasons.seasons().size(), pastSeasons.players());
        }
    }
}
