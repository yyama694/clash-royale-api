package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.ClanResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.domain.ClanMates;
import com.example.clashroyaleapi.domain.ClanSearchResult;
import com.example.clashroyaleapi.domain.ClanWarParticipation;
import com.example.clashroyaleapi.domain.GameText;
import com.example.clashroyaleapi.domain.MemberSortKey;
import com.example.clashroyaleapi.domain.SortDirection;
import com.example.clashroyaleapi.service.ClanService;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.web.view.ClanJoinView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Controller
@RequestMapping("/clan")
public class ClanController {

    private final ClanService clanService;
    private final ViewMapper viewMapper;
    private final FavoriteCookies favoriteCookies;
    private final PageSummaries pageSummaries;
    private final RankingHistoryService rankingHistoryService;

    public ClanController(ClanService clanService, ViewMapper viewMapper, FavoriteCookies favoriteCookies,
            PageSummaries pageSummaries, RankingHistoryService rankingHistoryService) {
        this.clanService = clanService;
        this.viewMapper = viewMapper;
        this.favoriteCookies = favoriteCookies;
        this.pageSummaries = pageSummaries;
        this.rankingHistoryService = rankingHistoryService;
    }

    /** クランタグ・クラン名のどちらでも受け取る検索の受け口。 */
    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "1") int page, Model model) {
        if (q == null || q.isBlank()) {
            return "redirect:/";
        }
        return switch (clanService.search(q, page)) {
            case ClanSearchResult.Found found -> "redirect:/clan/"
                    + UriUtils.encodePathSegment(Tags.toPathSegment(found.clan().tag()), StandardCharsets.UTF_8);
            case ClanSearchResult.Candidates candidates -> {
                int shownTo = candidates.offset() + candidates.clans().size();
                int currentPage = candidates.offset() / ClanService.SEARCH_PAGE_SIZE + 1;
                model.addAttribute("query", q);
                model.addAttribute("candidates", viewMapper.toClanSummaries(candidates.clans()));
                model.addAttribute("total", candidates.total());
                model.addAttribute("from", candidates.offset() + 1);
                model.addAttribute("to", shownTo);
                model.addAttribute("prevPage", currentPage > 1 ? currentPage - 1 : null);
                model.addAttribute("nextPage", shownTo < candidates.total() ? currentPage + 1 : null);
                yield "clan-search";
            }
            case ClanSearchResult.NotFound notFound -> {
                model.addAttribute("query", notFound.query());
                yield "clan-search";
            }
        };
    }

    @GetMapping("/{tag}")
    public String clan(@PathVariable String tag,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String favoriteLimit,
            Model model, Locale locale, HttpServletRequest request, HttpServletResponse response) {
        ClanResponse clan = clanService.findClan(tag);
        // 指定が無ければゲーム内のクランの順位で並べ、その列に並びの印を出す(何の順か分かるように)。
        MemberSortKey sortKey = MemberSortKey.from(sortBy).orElse(MemberSortKey.RANK);
        SortDirection direction = SortDirection.from(sortDir);
        String clanName = GameText.stripFormatting(clan.name());
        String clanPathTag = Tags.toPathSegment(clan.tag());
        ClanJoinView join = viewMapper.toClanJoin(clan, locale);

        model.addAttribute("clan", clan);
        model.addAttribute("clanName", clanName);
        model.addAttribute("clanPathTag", clanPathTag);
        model.addAttribute("join", join);
        model.addAttribute("shareText", pageSummaries.clanShareText(clanName, join, locale));
        favoriteCookies.addButtonState(model, request, response, FavoriteKind.CLAN, clanPathTag, clanName,
                favoriteLimit != null);
        model.addAttribute("members",
                viewMapper.toMembers(clanService.sortMembers(clan.memberList(), sortKey, direction),
                        rankingHistoryService.currentWorldRanks(), locale));
        model.addAttribute("sortBy", sortKey.code());
        model.addAttribute("sortDir", direction.code());

        // クラン対戦の取得に失敗してもメンバー一覧は表示したいので、ここだけは個別に握る。
        ClanWarParticipation war = null;
        try {
            war = clanService.findWarParticipation(clan).orElse(null);
            if (war != null) {
                model.addAttribute("war", viewMapper.toClanWar(war));
            } else {
                model.addAttribute("warNotParticipating", true);
            }
        } catch (ClashRoyaleApiException e) {
            model.addAttribute("warErrorKey", e.messageKey());
        }
        try {
            model.addAttribute("warHistory", viewMapper.toClanWarHistory(clanService.findWarHistory(clan), locale));
            if (war != null && !war.battleDay()) {
                clanService.findLastWarParticipation(clan)
                        .ifPresent(last -> model.addAttribute("lastWar", viewMapper.toLastWar(last, locale)));
            }
        } catch (ClashRoyaleApiException e) {
            model.addAttribute("warHistoryErrorKey", e.messageKey());
        }

        model.addAttribute("pageTitle", pageSummaries.clanTitle(clan, clanName, locale));
        model.addAttribute("pageDescription", pageSummaries.clanSummary(clan, clanName, join, war, locale));
        return "clan";
    }

    /**
     * プレイヤー情報画面の「クランの仲間」(画面の一部)。公式APIをもう1回呼ぶので、画面を出した後にJSで取りに来る
     * (JSを動かさないボットの分まで呼ばないため)。本人がメンバーにいなければ204で、画面では欄を消す。
     */
    @GetMapping("/{tag}/mates")
    public String mates(@PathVariable String tag, @RequestParam String player, Model model,
            HttpServletResponse response) {
        Optional<ClanMates> mates = ClanMates.of(clanService.findClan(tag).memberList(), player);
        if (mates.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return null;
        }
        model.addAttribute("clanMates", viewMapper.toClanMates(mates.get()));
        return "fragments/layout :: clanMates(clanMates=${clanMates})";
    }
}
