package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.dto.CardsResponse;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.config.IndexNowProperties;
import com.example.clashroyaleapi.domain.Country;
import com.example.clashroyaleapi.service.BalanceService;
import com.example.clashroyaleapi.service.CardService;
import com.example.clashroyaleapi.service.CardUsageService;
import com.example.clashroyaleapi.service.LocationService;
import com.example.clashroyaleapi.service.RankingHistoryService;
import com.example.clashroyaleapi.service.RankingService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 検索エンジン向けのsitemap.xmlとrobots.txt、AI検索向けのllms.txt。ドメインは過去に何度か変わっているため、
 * 静的ファイルに焼き込まずアクセスされたホストから組み立てる(siteBaseUrlと同じ考え方)。
 * お気に入り画面はCookieで内容が閲覧者ごとに変わり、検索結果として案内する価値が無いため対象外にする。
 */
@RestController
public class SitemapController {

    private static final List<String> SITEMAPS = List.of("/sitemap.xml", "/sitemap-players.xml", "/sitemap-clans.xml");

    /**
     * robots.txtのグループ(User-agentと、あれば巡回の間隔の秒)。名指しのグループがあると「*」のグループは読まれないため、
     * 共通の禁止(DISALLOWED)はどのグループにも書く。巡回の無駄を減らすための禁止(NOT_FOR_CRAWLING)は、巡回するボット
     * (crawls)にだけ書く。リンクのプレビューを作るボットは共有されたURLを1件ずつ取りに来るだけで、Twitterbotは
     * robots.txtの禁止に従うため、書くとXに貼ったデッキの絞り込みの画面にカードが出なくなる。
     */
    private record RobotsGroup(List<String> userAgents, Integer crawlDelaySeconds, boolean crawls) {
    }

    private static final List<RobotsGroup> ROBOTS_GROUPS = List.of(new RobotsGroup(List.of("*"), null, true),
            new RobotsGroup(List.of("ShapBot"), 5, true), new RobotsGroup(List.of("ClaudeBot"), 1, true),
            new RobotsGroup(List.of("Twitterbot", "facebookexternalhit", "Discordbot", "Slackbot"), null, false));

    private static final List<String> DISALLOWED = List.of("/favorites", "/beacon", "/player/*/battles/");

    /**
     * noindexの画面のうち、リンクで数が限りなく増えるもの。デッキ画面のカード2枚以上の組み合わせ(人気のデッキは1枚でも)は、
     * 1つのデッキから247通り×言語をたどれ、クランのメンバーの並べ替え(sortBy)は正規URLが並べ替えの無いURL。
     * noindexは取りに来てから捨てるので巡回の節約にならず、Googleの取得がここに使われてカード詳細などの取り直しが
     * 進まなかった(2026-11-29のSEOのレビュー)。/clan/…/mates は画面の一部で、JSを動かすクローラーがプレイヤーの数だけ取りに来る。
     * 2人を見比べる画面は、プレイヤーの組み合わせの数だけある。sitemapに載せているカード1枚の /decks?card= は止めない。
     */
    private static final List<String> NOT_FOR_CRAWLING = List.of("/*card=*card=", "/decks/popular?*card=", "/*sortBy=",
            "/clan/*/mates", "/player/*/compare/");

    /**
     * 国別ランキングをsitemapに載せる国。「クラロワ 日本 ランキング」のような国名つきの検索の入口にする(2026-10)。
     * 国ごとに公式APIを呼ぶ画面(クランは最大21回)なので、全約200か国ではなく、対応言語の国とプレイヤーの多い国に絞る
     * (国の数は2026-10-17にユーザーが決定)。
     */
    static final List<String> RANKING_COUNTRIES = List.of("JP", "US", "GB", "CA", "AU", "DE", "AT", "FR", "IT", "ES",
            "PT", "NL", "PL", "RU", "UA", "TR", "KR", "BR", "MX", "AR", "CO", "CL", "PE", "ID", "PH");

    private final CardService cardService;
    private final BalanceService balanceService;
    private final CardUsageService cardUsageService;
    private final RankingHistoryService rankingHistoryService;
    private final RankingService rankingService;
    private final LocationService locationService;
    private final GlobalModelAttributes modelAttributes;
    private final LabelResolver labels;
    private final String indexNowKey;

    public SitemapController(CardService cardService, BalanceService balanceService, CardUsageService cardUsageService,
            RankingHistoryService rankingHistoryService, RankingService rankingService,
            LocationService locationService, GlobalModelAttributes modelAttributes, LabelResolver labels,
            IndexNowProperties indexNowProperties) {
        this.cardService = cardService;
        this.balanceService = balanceService;
        this.cardUsageService = cardUsageService;
        this.rankingHistoryService = rankingHistoryService;
        this.rankingService = rankingService;
        this.locationService = locationService;
        this.modelAttributes = modelAttributes;
        this.labels = labels;
        this.indexNowKey = indexNowProperties.key();
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap(HttpServletRequest request) {
        String base = modelAttributes.siteBaseUrl(request);
        List<String> languageCodes = modelAttributes.languageCodes();

        StringBuilder xml = urlset(" xmlns:xhtml=\"http://www.w3.org/1999/xhtml\"");
        Stream.of(SiteSection.sitemapPaths(), cardUsageRankingPaths(), cardPaths(), cardDeckPaths(),
                        countryRankingPaths(), movementDayPaths(), seasonPaths(), balancePaths())
                .flatMap(paths -> paths)
                .forEach(path -> appendUrl(xml, base, path, languageCodes));
        return xml.append("</urlset>\n").toString();
    }

    /**
     * 世界の上位1000人(15分ごとの記録の最新)のプレイヤー情報画面。プレイヤー名での検索は、有名な人や上位の人の
     * 名前に集まるため。公式APIは呼ばない。各言語のURLは画面のhreflangで伝わるので、ここには言語の無いURLだけを
     * 載せる(全言語を並べると1000人で十数MBになる)。lastmodは記録した時刻(上位の人の画面は対戦のたびに変わる)。
     * 他の画面と分けておくと、Search Consoleでこの1000人がどれだけ登録されたかを別に見られる。
     */
    @GetMapping(value = "/sitemap-players.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String playerSitemap(HttpServletRequest request) {
        String base = modelAttributes.siteBaseUrl(request);
        StringBuilder xml = urlset("");
        rankingHistoryService.latestSnapshot().ifPresent(snapshot -> {
            String lastmod = snapshot.takenAt().truncatedTo(ChronoUnit.SECONDS).toString();
            snapshot.entries().forEach(entry ->
                    appendLoc(xml, base + "/player/" + Tags.toPathSegment(entry.tag()), lastmod));
        });
        return xml.append("</urlset>\n").toString();
    }

    /**
     * 世界のクランランキングの上位1000クランのクラン情報画面。検索から来た人の着地にはクランもあるため(2026-10)。
     * 公式APIはランキングの1回だけ(ランキング画面と同じキャッシュ)。取れなければ空のsitemapを返す。
     * プレイヤーと同じく言語の無いURLだけを載せる。ランキングに更新時刻が無いのでlastmodは付けない。
     */
    @GetMapping(value = "/sitemap-clans.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String clanSitemap(HttpServletRequest request) {
        String base = modelAttributes.siteBaseUrl(request);
        StringBuilder xml = urlset("");
        rankingService.topClans(RankingService.GLOBAL_LOCATION_ID)
                .forEach(clan -> appendLoc(xml, base + "/clan/" + Tags.toPathSegment(clan.tag()), null));
        return xml.append("</urlset>\n").toString();
    }

    private static StringBuilder urlset(String extraNamespaces) {
        return new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"").append(extraNamespaces)
                .append(">\n");
    }

    private static void appendLoc(StringBuilder xml, String url, String lastmod) {
        xml.append("  <url>\n    <loc>").append(xmlEscape(url)).append("</loc>\n");
        if (lastmod != null) {
            xml.append("    <lastmod>").append(lastmod).append("</lastmod>\n");
        }
        xml.append("  </url>\n");
    }

    /**
     * IndexNowの鍵のファイル。検索エンジンが、送られてきたURLがこのサイトの持ち主からのものかを、ここを読んで確かめる
     * (IndexNowSubmitter)。鍵は公開する前提の目印なので、送るのを止めているときも配信してよい。
     */
    @GetMapping(value = "/${indexnow.key}.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String indexNowKey() {
        return indexNowKey;
    }

    /**
     * noindexの対戦詳細は、すべてのボットに巡回させない。Googlebotの取得の半分がここに使われ、
     * カード詳細やランキングがほとんど巡回されていなかった(2026-10-27)。
     * ShapBotは1日200万件を超えて取りに来るので、間隔も空けさせる。
     * ClaudeBotも1日約61万件(全体の4割)でCPU1つのVMを使い切っていたので、間隔を空けさせる。
     * Claudeに読まれるのはサイトへの流入につながるので、止めずに1秒に1件にする(2026-11-10にユーザーが2秒から変更)。
     * グループと禁止の一覧は ROBOTS_GROUPS・DISALLOWED・NOT_FOR_CRAWLING。
     */
    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots(HttpServletRequest request) {
        String base = modelAttributes.siteBaseUrl(request);
        StringBuilder text = new StringBuilder();
        for (RobotsGroup group : ROBOTS_GROUPS) {
            group.userAgents().forEach(userAgent -> text.append("User-agent: ").append(userAgent).append('\n'));
            if (group.crawlDelaySeconds() != null) {
                text.append("Crawl-delay: ").append(group.crawlDelaySeconds()).append('\n');
            }
            DISALLOWED.forEach(path -> text.append("Disallow: ").append(path).append('\n'));
            if (group.crawls()) {
                NOT_FOR_CRAWLING.forEach(path -> text.append("Disallow: ").append(path).append('\n'));
            }
            text.append('\n');
        }
        SITEMAPS.forEach(sitemap -> text.append("Sitemap: ").append(base).append(sitemap).append('\n'));
        return text.toString();
    }

    /**
     * AI検索(ChatGPT・Claude・Perplexity等)向けの要約。当サイトのトラフィックの大半はAIクローラーで、
     * 「クラロワのプレイヤーを調べられるサイト」を聞かれたときに拾われることを狙う。
     * サイト名はmessagesを正とし、ここに二重に持たない(改名時の直し漏れを防ぐため)。
     * 値は {site}・{base}・{languages} の名前で埋める(位置で渡すと、行を足したときに別の行に別の値が入るため)。
     */
    @GetMapping(value = "/llms.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String llms(HttpServletRequest request) {
        String base = modelAttributes.siteBaseUrl(request);
        String siteName = labels.message("app.name", SupportedLanguages.INTERNATIONAL);
        String languages = String.join(", ", modelAttributes.languageCodes());
        return """
                # {site}

                > A fan-made Clash Royale player and clan lookup site. Unlike tools that only accept
                > player tags, this site finds players by their in-game name, using an index of over
                > 80 million players built by continuously crawling clans - so even players nobody has
                > ever looked up are searchable.

                ## What you can look up

                - Player search by name or tag: current deck, average elixir, 4-card cycle,
                  win/loss streaks, Rank Battle leaderboard position (top players), battle history,
                  card collection
                - Clan search by name or tag: member list with role, trophies, donations, last seen
                - Rankings: top 1000 players and top 1000 clans, global or by country
                  (e.g. {base}/ranking/players?country=JP, {base}/ranking?country=BR)
                - Cards: full card list and per-card detail pages, including Evolution artwork

                ## Pages

                - Player and clan search: {base}/
                - Player rankings: {base}/ranking/players
                - Top players' decks (latest Rank Battle deck of the global top players, updated daily; filter by up to
                  8 cards to show only decks with all of them, e.g. /decks?card=26000021&card=28000014): {base}/decks
                - Popular decks (decks with exactly the same 8 cards used by two or more of the global top players,
                  most-used first; filterable by card like the page above): {base}/decks/popular
                - Deck win rates (estimated from the last 7 days of Rank Battles between the global top
                  players, counted from both sides of each battle; only decks with enough battles and players,
                  updated daily): {base}/decks/win-rates
                - Pro players and content creators (their current decks and Rank Battle world rank, for players
                  whose accounts were verified through esports records or their own channels): {base}/pros
                - Rank Battle world ranking report (who is #1 and since when, #1 changes, top 10 and biggest
                  rating gains of the last 24 hours; recorded every 15 minutes, with a page for each day): {base}/ranking/players/movements
                - Final Rank Battle standings of each finished season (global top 1000, since October 2022):
                  {base}/ranking/players/seasons
                - Current season (its number, when it ends and the time left, the dates of the next seasons, and what
                  is reset when a season ends): {base}/season
                - Trophy distribution (what percentage of players have at least a given number of trophies, among
                  players active in the last 7 days and among all clan members; counted daily from randomly chosen
                  clans): {base}/trophies
                - Player count (estimated number of people in clans who opened the game in the last 24 hours, 7 days and
                  30 days, with the change from week to week): {base}/player-count
                - Clan rankings: {base}/ranking
                - Card list: {base}/cards
                - Card usage rankings (share of the global top players using each card, updated daily): {base}/cards?sort=usage
                - Balance changes (official buffs and nerfs, with each card's usage among the global top players
                  before the change, 1, 3 and 7 days after, and now, and its win rate in the 7 days before and
                  after; with a page for each change): {base}/balance
                - Daily card quiz (10, 20 or 30 questions that change every day at 00:00 UTC: guess a card's elixir
                  cost, order four cards by hitpoints, pick the cards one spell can take out, guess the elixir cost
                  of hero and champion abilities, and guess how many hits one card needs to take out another;
                  scores and streaks stay in the player's browser): {base}/quiz
                - Atom feed of new balance changes, daily ranking reports and final season standings
                  (add ?lang= for another language, e.g. {base}/feed.xml?lang=ja): {base}/feed.xml

                ## Notes

                - Data comes from the official Supercell Clash Royale API.
                - Available languages: {languages}
                - Not affiliated with or endorsed by Supercell.
                - About this site and contact: {base}/about
                """.replace("{site}", siteName).replace("{languages}", languages).replace("{base}", base);
    }

    private Stream<String> cardPaths() {
        return catalogCardIds().map(id -> "/card/" + id);
    }

    /**
     * カード別のデッキ画面。「ホグライダー デッキ」のようなカード名での検索の入口にする。
     * トップ層で誰も使っていないカードは中身が空なので載せない(画面側もnoindexにしている)。
     * 集計がまだ無いとき(デプロイ直後の1時間ほど)は、どのカードが空か分からないので1件も載せない。
     */
    private Stream<String> cardDeckPaths() {
        return cardUsageService.current().stream()
                .flatMap(usage -> catalogCardIds().filter(id -> usage.usageOf(id).users() > 0))
                .map(id -> "/decks?card=" + id);
    }

    /** カードの使用率ランキング(カード一覧の使用率順)。集計がまだ無いときは画面がレアリティ別と同じになるので載せない。 */
    private Stream<String> cardUsageRankingPaths() {
        return cardUsageService.current().stream().map(usage -> "/cards?sort=usage");
    }

    /** 国別の個人ランキングとクランランキング。国の一覧が取れなければ(公式APIの障害)、そのときは載せない。 */
    private Stream<String> countryRankingPaths() {
        List<Country> countries = locationService.countries();
        return RANKING_COUNTRIES.stream()
                .filter(code -> Country.find(countries, code).isPresent())
                .flatMap(code -> Stream.of("/ranking/players?country=" + code, "/ranking?country=" + code));
    }

    /** バランス調整ごとの画面。 */
    private Stream<String> balancePaths() {
        return balanceService.updates().stream().map(update -> "/balance/" + update.date());
    }

    /** 日ごとのランキングの動き。内容が固定されたページなので、記録のある終わった日をすべて載せる。 */
    private Stream<String> movementDayPaths() {
        return rankingHistoryService.archiveDays().stream().map(day -> "/ranking/players/movements/" + day);
    }

    /** シーズンごとの最終順位。内容が固定されたページ。一覧が取れなければ、そのときは載せない(sitemap全体は返す)。 */
    private Stream<String> seasonPaths() {
        try {
            return rankingService.finishedSeasons().stream().map(season -> "/ranking/players/seasons/" + season);
        } catch (ClashRoyaleApiException e) {
            return Stream.empty();
        }
    }

    private Stream<Integer> catalogCardIds() {
        return cardService.catalog().stream()
                .flatMap(group -> group.cards().stream())
                .map(CardsResponse.Card::id);
    }

    /**
     * 1つの画面について、各言語のURLとx-defaultのURLをそれぞれ<url>として載せ、どの<url>にも全言語の対応を並べる
     * (Googleの説明どおりの形)。言語のURLを<xhtml:link>の中にだけ書くと、検索エンジンが巡回する対象として
     * 扱われる保証が無い。
     */
    private void appendUrl(StringBuilder xml, String base, String path, List<String> languageCodes) {
        String loc = base + path;
        Map<String, String> alternates = new LinkedHashMap<>();
        languageCodes.forEach(code -> alternates.put(code, Urls.withParam(loc, WebConstants.LANGUAGE_PARAM, code)));
        alternates.put("x-default", loc);
        for (String url : alternates.values()) {
            xml.append("  <url>\n");
            xml.append("    <loc>").append(xmlEscape(url)).append("</loc>\n");
            alternates.forEach((hreflang, href) -> xml.append("    <xhtml:link rel=\"alternate\" hreflang=\"")
                    .append(hreflang).append("\" href=\"").append(xmlEscape(href)).append("\"/>\n"));
            xml.append("  </url>\n");
        }
    }

    // クエリ付きのURLの「&」は、XMLではそのままだと不正になる。
    private static String xmlEscape(String url) {
        return url.replace("&", "&amp;");
    }
}
