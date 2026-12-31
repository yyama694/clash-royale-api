package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.domain.PlayerCensus;
import com.example.clashroyaleapi.service.PlayerCensusService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Locale;

/**
 * トロフィーの分布(そのトロフィーが上位何%か)と、クラロワの人口。どちらも公式の数字が無いのに、多くの言語で
 * 検索されている。同じ標本({@link PlayerCensusService})から出す。
 */
@Controller
public class PlayerCensusController {

    private final PlayerCensusService playerCensusService;
    private final ViewMapper viewMapper;
    private final PageSummaries pageSummaries;

    public PlayerCensusController(PlayerCensusService playerCensusService, ViewMapper viewMapper,
            PageSummaries pageSummaries) {
        this.playerCensusService = playerCensusService;
        this.viewMapper = viewMapper;
        this.pageSummaries = pageSummaries;
    }

    @GetMapping("/trophies")
    public String trophies(Model model, Locale locale) {
        PlayerCensus census = censusOrNull(model);
        model.addAttribute("pageTitle", pageSummaries.trophiesTitle(census, locale));
        if (census != null) {
            String lead = pageSummaries.trophiesLead(census, locale);
            model.addAttribute("pageDescription", lead);
            model.addAttribute("distribution", viewMapper.toTrophyDistribution(census, lead, locale));
        }
        return "trophies";
    }

    @GetMapping("/player-count")
    public String playerCount(Model model, Locale locale) {
        PlayerCensus census = censusOrNull(model);
        model.addAttribute("pageTitle", pageSummaries.playerCountTitle(census, locale));
        if (census != null) {
            String lead = pageSummaries.playerCountLead(census, locale);
            model.addAttribute("pageDescription", lead);
            model.addAttribute("playerCount",
                    viewMapper.toPlayerCount(census, playerCensusService.weeks(), lead, locale));
        }
        return "player-count";
    }

    /** 標本がまだ1つも無い間(初めて動かした日の1時間ほど)は中身が空なので、検索結果に出さない。 */
    private PlayerCensus censusOrNull(Model model) {
        PlayerCensus census = playerCensusService.latest().orElse(null);
        model.addAttribute("noindex", census == null);
        return census;
    }
}
