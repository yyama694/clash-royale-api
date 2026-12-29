package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.service.RankingService;
import com.example.clashroyaleapi.web.view.SeasonScheduleView;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Instant;
import java.util.Locale;

/**
 * 今のシーズンがいつ終わるかと、これからのシーズンの日程。「シーズン いつまで」はどの言語でも検索されていて、
 * 日程は決まりから計算できるので(SeasonCalendar)、固定のURLの画面を置く。
 */
@Controller
public class SeasonScheduleController {

    /** 今のシーズンの後に並べるシーズンの数。 */
    private static final int UPCOMING_SEASONS = 5;

    private static final int RANKING_SIZE = 10;

    private final RankingService rankingService;
    private final ViewMapper viewMapper;
    private final PageSummaries pageSummaries;

    public SeasonScheduleController(RankingService rankingService, ViewMapper viewMapper,
            PageSummaries pageSummaries) {
        this.rankingService = rankingService;
        this.viewMapper = viewMapper;
        this.pageSummaries = pageSummaries;
    }

    @GetMapping("/season")
    public String schedule(Model model, Locale locale) {
        SeasonScheduleView schedule = viewMapper.toSeasonSchedule(Instant.now(), UPCOMING_SEASONS, locale);
        model.addAttribute("schedule", schedule);
        model.addAttribute("pageTitle", pageSummaries.seasonScheduleTitle(schedule, locale));
        model.addAttribute("pageDescription", pageSummaries.seasonScheduleSummary(schedule, locale));
        model.addAttribute("finalStandingsSize", RankingService.MAX_PLAYER_RANKING_SIZE);
        model.addAttribute("rankingSize", RANKING_SIZE);
        model.addAttribute("ranking", viewMapper.toPlayerRanking(
                rankingService.topPlayers(RankingService.GLOBAL_LOCATION_ID, RANKING_SIZE), locale));
        return "season-schedule";
    }
}
