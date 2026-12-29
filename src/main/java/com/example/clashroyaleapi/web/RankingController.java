package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.dto.ClanRankingResponse;
import com.example.clashroyaleapi.service.LocationService;
import com.example.clashroyaleapi.service.PlayerRanking;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.service.RankingService;
import com.example.clashroyaleapi.web.view.ClanRankingRowView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Controller
public class RankingController {

    // トップページ(概要のみ)より多く見せる画面なので、取得できる最大件数をそのまま出す。
    private static final int PLAYER_RANKING_SIZE = RankingService.MAX_PLAYER_RANKING_SIZE;

    private final RankingService rankingService;
    private final RankingScope rankingScope;
    private final LocationService locationService;
    private final RankingHistoryService rankingHistoryService;
    private final ViewMapper viewMapper;
    private final PageSummaries pageSummaries;

    public RankingController(RankingService rankingService, RankingScope rankingScope,
            LocationService locationService, RankingHistoryService rankingHistoryService, ViewMapper viewMapper,
            PageSummaries pageSummaries) {
        this.rankingService = rankingService;
        this.rankingScope = rankingScope;
        this.locationService = locationService;
        this.rankingHistoryService = rankingHistoryService;
        this.viewMapper = viewMapper;
        this.pageSummaries = pageSummaries;
    }

    @GetMapping("/ranking")
    public String ranking(@RequestParam(required = false) String country, HttpServletRequest request,
            HttpServletResponse response, Model model, Locale locale) {
        RankingScope.Scope scope = rankingScope.resolve(country, request, response, model, locale);

        // 1000件×2タブを最初から描くとHTMLが大きくなるため、個人ランキング画面と同じく
        // 最初は開いているタブだけを描き、もう一方は切り替えたときに下の table で取りに来る。
        model.addAttribute("globalRanking", List.of());
        model.addAttribute("localRanking", List.of());
        // 国を指定したURL(?country=JP)は国名つきの検索の入口なので、タイトル・見出し・説明文もその国のものにする。
        if (scope.localTabActive()) {
            scope.country().ifPresent(selected -> {
                List<ClanRankingResponse.RankedClan> clans = rankingService.topClans(selected.locationId());
                String countryName = viewMapper.countryName(selected, locale);
                model.addAttribute("localRanking", toClanRankingRows(selected.locationId(), clans, locale));
                model.addAttribute("heading", pageSummaries.countryClanRankingHeading(countryName, locale));
                model.addAttribute("pageTitle", pageSummaries.countryClanRankingTitle(countryName, locale));
                model.addAttribute("pageDescription",
                        pageSummaries.countryClanRankingSummary(countryName, clans, locale));
            });
        } else {
            List<ClanRankingResponse.RankedClan> clans = rankingService.topClans(RankingService.GLOBAL_LOCATION_ID);
            model.addAttribute("globalRanking",
                    toClanRankingRows(RankingService.GLOBAL_LOCATION_ID, clans, locale));
            model.addAttribute("pageTitle", pageSummaries.clanRankingTitle(RankingService.CLAN_RANKING_SIZE, locale));
            model.addAttribute("pageDescription",
                    pageSummaries.clanRankingSummary(clans, RankingService.CLAN_RANKING_SIZE, locale));
        }
        // 注記の「上位n件」を文言に直書きすると定数を変えたときにずれるため、件数も渡す。
        model.addAttribute("clanRankingSize", RankingService.CLAN_RANKING_SIZE);
        model.addAttribute("warTrophiesRankLimit", RankingService.WAR_TROPHIES_RANK_LIMIT);
        return "ranking";
    }

    /** タブを切り替えたときに、その国(未指定ならグローバル)の表だけを返す。画面のHTMLは返さない。 */
    @GetMapping("/ranking/table")
    public String rankingTable(@RequestParam(required = false) String country, Model model, Locale locale) {
        model.addAttribute("rows", clanLocationIdFor(country).map(id -> toClanRankingRows(id, locale))
                .orElseGet(List::of));
        // 国別タブはすでにその国に絞っているため、グローバルタブだけ「国・地域」列を出す。
        model.addAttribute("showLocation", isGlobal(country));
        return "fragments/layout :: rankingTable(rows=${rows}, showLocation=${showLocation})";
    }

    /** 国の指定が無ければ世界のランキング。 */
    private static boolean isGlobal(String country) {
        return country == null || country.isBlank();
    }

    private Optional<String> clanLocationIdFor(String country) {
        if (isGlobal(country)) {
            return Optional.of(RankingService.GLOBAL_LOCATION_ID);
        }
        return locationService.byCountryCode(locationService.countries(), country).map(c -> c.locationId());
    }

    /** クランスコアが上限で並ぶ上位クランを見分けられるよう、上位だけクラン対戦トロフィーを添える。 */
    private List<ClanRankingRowView> toClanRankingRows(String locationId, Locale locale) {
        return toClanRankingRows(locationId, rankingService.topClans(locationId), locale);
    }

    private List<ClanRankingRowView> toClanRankingRows(String locationId, List<ClanRankingResponse.RankedClan> clans,
            Locale locale) {
        return viewMapper.toClanRankingRows(clans, rankingService.warTrophiesOfTopClans(locationId, clans), locale);
    }

    @GetMapping("/ranking/players")
    public String playerRanking(@RequestParam(required = false) String country, HttpServletRequest request,
            HttpServletResponse response, Model model, Locale locale) {
        RankingScope.Scope scope = rankingScope.resolve(country, request, response, model, locale);

        // 1000人×2タブを最初から描くとHTMLが1.6MBになり、低スペックVMでは表示に数秒かかる。
        // 最初は開いているタブだけを描き、もう一方は切り替えたときに下の table で取りに来る。
        // 描かないタブは null にしておく(テンプレートは開いているタブしか描かない)。
        model.addAttribute("globalRanking", null);
        model.addAttribute("localRanking", null);
        if (scope.localTabActive()) {
            scope.country().ifPresent(selected -> {
                PlayerRanking ranking = rankingService.topPlayers(selected.locationId(), PLAYER_RANKING_SIZE);
                String countryName = viewMapper.countryName(selected, locale);
                model.addAttribute("localRanking", viewMapper.toPlayerRanking(ranking, locale));
                model.addAttribute("heading", pageSummaries.countryPlayerRankingHeading(countryName, locale));
                model.addAttribute("pageTitle", pageSummaries.countryPlayerRankingTitle(countryName, locale));
                model.addAttribute("pageDescription",
                        pageSummaries.countryPlayerRankingSummary(countryName, ranking, locale));
            });
        } else {
            PlayerRanking ranking = rankingService.topPlayers(RankingService.GLOBAL_LOCATION_ID, PLAYER_RANKING_SIZE);
            model.addAttribute("globalRanking", viewMapper.toPlayerRanking(ranking,
                    rankingHistoryService.dayAgoSnapshot().orElse(null), locale));
            model.addAttribute("pageTitle", pageSummaries.playerRankingTitle(PLAYER_RANKING_SIZE, locale));
            model.addAttribute("pageDescription",
                    pageSummaries.playerRankingSummary(ranking, PLAYER_RANKING_SIZE, locale));
        }
        model.addAttribute("playerRankingSize", PLAYER_RANKING_SIZE);
        model.addAttribute("seasonEndsIn", viewMapper.seasonEndsIn(Instant.now(), locale));
        return "player-ranking";
    }

    /** タブを切り替えたときに、その国(未指定ならグローバル)の表だけを返す。画面のHTMLは返さない。 */
    @GetMapping("/ranking/players/table")
    public String playerRankingTable(@RequestParam(required = false) String country, Model model, Locale locale) {
        // 24時間の変化は世界の記録しか無いので、世界のタブだけに付ける。
        boolean global = isGlobal(country);
        model.addAttribute("ranking", viewMapper.toPlayerRanking(playerRankingFor(country),
                global ? rankingHistoryService.dayAgoSnapshot().orElse(null) : null, locale));
        return "fragments/layout :: playerRankingTable(ranking=${ranking}, detailed=true)";
    }

    private PlayerRanking playerRankingFor(String country) {
        if (isGlobal(country)) {
            return rankingService.topPlayers(RankingService.GLOBAL_LOCATION_ID, PLAYER_RANKING_SIZE);
        }
        // 国が一覧に無ければ、グローバルの内容をその国のものとして見せないよう空にする(画面は「取得できません」を出す)。
        return locationService.byCountryCode(locationService.countries(), country)
                .map(c -> rankingService.topPlayers(c.locationId(), PLAYER_RANKING_SIZE))
                .orElseGet(PlayerRanking::unavailable);
    }
}
