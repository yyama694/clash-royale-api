package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.domain.PlayerComparison;
import com.example.clashroyaleapi.service.PlayerService;
import com.example.clashroyaleapi.service.PlayerWithBattles;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 2人を見比べる画面。プレイヤー情報画面の「〇〇と見比べる」から開く。
 * 組み合わせの数だけURLがあるので、検索結果には出さず(noindex)、巡回もさせない(SitemapController)。
 */
@Controller
public class PlayerComparisonController {

    private final PlayerService playerService;
    private final ViewMapper viewMapper;
    private final PageSummaries pageSummaries;

    public PlayerComparisonController(PlayerService playerService, ViewMapper viewMapper, PageSummaries pageSummaries) {
        this.playerService = playerService;
        this.viewMapper = viewMapper;
        this.pageSummaries = pageSummaries;
    }

    @GetMapping("/player/{tag}/compare/{otherTag}")
    public String compare(@PathVariable String tag, @PathVariable String otherTag, Model model, Locale locale) {
        if (Tags.normalize(tag).equals(Tags.normalize(otherTag))) {
            return "redirect:/player/" + UriUtils.encodePathSegment(Tags.toPathSegment(tag), StandardCharsets.UTF_8);
        }
        List<PlayerWithBattles> players = playerService.findWithBattles(List.of(tag, otherTag));
        Instant now = Instant.now();
        List<PlayerComparison.Side> sides = players.stream()
                .map(player -> PlayerComparison.Side.of(player.player(), player.battleLog(), now))
                .toList();
        PlayerComparison comparison = new PlayerComparison(sides.getFirst(), sides.getLast());
        model.addAttribute("comparison", viewMapper.toPlayerComparison(comparison, locale));
        // 2人とも取れなかったときは、理由はほぼ同じなので1つだけ出す(誰の分が無いかは、表の「—」で分かる)。
        players.stream().map(PlayerWithBattles::failure).filter(Objects::nonNull).findFirst()
                .ifPresent(failure -> model.addAttribute("battleLogErrorKey", failure.messageKey()));
        model.addAttribute("pageTitle", pageSummaries.comparisonTitle(comparison, locale));
        model.addAttribute("pageDescription", pageSummaries.comparisonSummary(comparison, locale));
        model.addAttribute("noindex", true);
        return "player-compare";
    }
}
