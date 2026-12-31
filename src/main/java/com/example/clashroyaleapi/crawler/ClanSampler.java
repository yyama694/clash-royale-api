package com.example.clashroyaleapi.crawler;

import com.example.clashroyaleapi.client.ClashRoyaleApiClient;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.exception.ApiAccessDeniedException;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.config.ClanSampleProperties;
import com.example.clashroyaleapi.domain.ClanSample;
import com.example.clashroyaleapi.domain.MemberActivity;
import com.example.clashroyaleapi.domain.TrophyHistogram;
import com.example.clashroyaleapi.service.PlayerCensusService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/**
 * 1日1回、巡回で見つけたクランから無作為に選び、メンバーのトロフィーと最後にゲームを開いた日を数える。
 * トロフィーの分布とクラロワの人口の画面の元になる。数え終わる前に再起動したら、同じ日の同じクランを最初から数え直す。
 */
class ClanSampler {

    private static final Logger log = LoggerFactory.getLogger(ClanSampler.class);

    private static final long DAYS_IN_MONTH = 30;
    private static final Duration FAILURE_PAUSE = Duration.ofMinutes(1);
    private static final Duration LONG_PAUSE = Duration.ofMinutes(30);

    private final ClashRoyaleApiClient apiClient;
    private final PlayerCensusService censusService;
    private final Path clanQueueDir;
    private final ClanSampleProperties properties;
    private final Clock clock;

    private Instant pausedUntil = Instant.MIN;
    private LocalDate date;
    private TagSample clans;
    private int next;
    private long activeInDay;
    private long activeInMonth;
    private long activeSquares;
    private TrophyHistogram members;
    private TrophyHistogram active;

    ClanSampler(ClashRoyaleApiClient apiClient, PlayerCensusService censusService, Path clanQueueDir,
            ClanSampleProperties properties, Clock clock) {
        this.apiClient = apiClient;
        this.censusService = censusService;
        this.clanQueueDir = clanQueueDir;
        this.properties = properties;
        this.clock = clock;
    }

    /** APIを1回呼ぶ分だけ進める。一定間隔で呼ばれる前提。 */
    void sampleNext() {
        Instant now = clock.instant();
        if (now.isBefore(pausedUntil)) {
            return;
        }
        try {
            if (clans == null) {
                LocalDate due = latestDue(now);
                if (censusService.latestDate().filter(last -> !last.isBefore(due)).isEmpty()) {
                    start(due);
                }
                return;
            }
            count(clans.tags().get(next), now);
            next++;
            if (next >= clans.tags().size()) {
                finish();
            }
        } catch (ApiAccessDeniedException e) {
            pause(LONG_PAUSE, "access denied (check the allowed IP addresses of the API key)");
        } catch (ClashRoyaleApiException e) {
            pause(FAILURE_PAUSE, e.toString());
        } catch (IOException e) {
            pause(LONG_PAUSE, "could not read the clans found so far: " + e);
        }
    }

    /** 今までに始めているはずの、最後の回の日付。 */
    private LocalDate latestDue(Instant now) {
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        return now.isBefore(today.atTime(properties.startAt()).toInstant(ZoneOffset.UTC)) ? today.minusDays(1) : today;
    }

    private void start(LocalDate due) throws IOException {
        TagSample drawn = TagSample.draw(TagQueue.knownTagFiles(clanQueueDir), properties.clans(), due.toEpochDay());
        if (drawn.tags().isEmpty()) {
            pause(LONG_PAUSE, "no clans found yet");
            return;
        }
        clans = drawn;
        date = due;
        next = 0;
        activeInDay = 0;
        activeInMonth = 0;
        activeSquares = 0;
        members = TrophyHistogram.EMPTY;
        active = TrophyHistogram.EMPTY;
        log.info("clan sampler: started counting the members of {} clans out of about {}", clans.tags().size(),
                clans.distinct());
    }

    private void count(String clanTag, Instant now) {
        long activeInClan = 0;
        for (ClanResponse.Member member : membersOf(clanTag)) {
            members = members.plus(member.trophies());
            OptionalLong days = MemberActivity.inactiveDays(member.lastSeen(), now);
            if (days.isEmpty()) {
                continue;
            }
            if (days.getAsLong() < 1) {
                activeInDay++;
            }
            if (days.getAsLong() < DAYS_IN_MONTH) {
                activeInMonth++;
            }
            if (!MemberActivity.isLongInactive(days)) {
                active = active.plus(member.trophies());
                activeInClan++;
            }
        }
        activeSquares += activeInClan * activeInClan;
    }

    private List<ClanResponse.Member> membersOf(String clanTag) {
        try {
            List<ClanResponse.Member> members = apiClient.getClanUncached(clanTag).memberList();
            return members == null ? List.of() : members;
        } catch (ResourceNotFoundException e) {
            // 解散したクラン。選ぶ元の一覧にも入っているので、飛ばさずに0人のクランとして数える(飛ばすと人口を多く見積もる)。
            return List.of();
        }
    }

    private void finish() {
        censusService.publish(new ClanSample(date, clans.distinct(), clans.tags().size(), activeInDay, activeInMonth,
                activeSquares, members, active));
        log.info("clan sampler: counted {} members ({} active in the last 7 days) in {} clans", members.total(),
                active.total(), clans.tags().size());
        clans = null;
    }

    private void pause(Duration duration, String reason) {
        pausedUntil = clock.instant().plus(duration);
        log.warn("clan sampler paused for {}: {}", duration, reason);
    }
}
