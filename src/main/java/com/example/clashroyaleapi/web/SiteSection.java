package com.example.clashroyaleapi.web;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * パスの最初の区切りごとの画面の種類と、その扱い。sitemap(SitemapController)・?lang= を付けるリンク
 * (LanguageLinkFilter)・言語ごとのURLを見せるか(GlobalModelAttributes)・通行証の確かめと他サイトからの送信の
 * 拒否の対象(WebConfig)は、どれもここから作る。
 * 新しい種類の画面を足したら、ここに足して扱いを決める(一覧を別々に持つと、足し忘れても画面は動くので気付けない)。
 */
public enum SiteSection {

    TOP("", Set.of(Treatment.SITEMAP), "/"),
    CARDS("cards", Set.of(Treatment.SITEMAP), "/cards"),
    // カード詳細はカードごとに SitemapController が載せる。
    CARD("card", Set.of(Treatment.SITEMAP)),
    DECKS("decks", Set.of(Treatment.SITEMAP, Treatment.HUMAN_CHECK), "/decks", "/decks/popular", "/decks/win-rates"),
    PROS("pros", Set.of(Treatment.SITEMAP), "/pros"),
    RANKING("ranking", Set.of(Treatment.SITEMAP), "/ranking", "/ranking/players", "/ranking/players/movements",
            "/ranking/players/seasons"),
    SEASON("season", Set.of(Treatment.SITEMAP), "/season"),
    TROPHIES("trophies", Set.of(Treatment.SITEMAP), "/trophies"),
    PLAYER_COUNT("player-count", Set.of(Treatment.SITEMAP), "/player-count"),
    BALANCE("balance", Set.of(Treatment.SITEMAP), "/balance"),
    QUIZ("quiz", Set.of(Treatment.SITEMAP), "/quiz"),
    ABOUT("about", Set.of(Treatment.SITEMAP), "/about"),
    PRIVACY("privacy", Set.of(Treatment.SITEMAP), "/privacy"),
    PLAYER("player", Set.of(Treatment.HUMAN_CHECK, Treatment.SINGLE_URL)),
    CLAN("clan", Set.of(Treatment.HUMAN_CHECK, Treatment.SINGLE_URL)),
    FAVORITES("favorites", Set.of(Treatment.CROSS_SITE_GUARD)),
    ME("me", Set.of(Treatment.CROSS_SITE_GUARD)),
    HUMAN_CHECK("human-check", Set.of(Treatment.CROSS_SITE_GUARD)),
    // 言語メニューで選んだ言語の保存(LanguageController)。画面ではない。
    LANGUAGE("language", Set.of(Treatment.CROSS_SITE_GUARD)),
    // 更新のフィード(FeedController)。画面ではないのでsitemapに載せず、RSSのボットが読めるよう通行証も求めない。
    FEED("feed.xml", Set.of());

    public enum Treatment {
        /**
         * sitemapに載せる。?lang= で開いた画面からのリンクにも ?lang= を付ける(検索エンジンが各言語の画面を
         * リンクでたどれるように)。プレイヤー・クランは、たどれる言語の版を増やすと巡回と公式APIの呼び出しが
         * 増えるので付けない(2026-11-28にユーザーが決定)。
         */
        SITEMAP,
        /**
         * 通行証(HumanCheckInterceptor)を持つ閲覧者にだけ出す。正体を隠したボットが取りに来るプレイヤー・クランの画面
         * (2026-11-12)と、絞り込みの組み合わせをたどられて1日数十万件取られたデッキ画面(2026-11-30)。
         */
        HUMAN_CHECK,
        /**
         * 検索エンジンには、言語の付かないURLを1つだけ見せる。hreflangを出さず、正規URLに ?lang= を付けず、言語メニューも
         * URLの無いボタンにする。1人につき11のURL(言語なしと10言語)があり、Googleの巡回の約3分の2が同じ人の言語違いに
         * 使われて、新しい人の画面まで回らなくなっていたため(2026-12-29)。?lang= 付きのURLは今までどおり開ける。
         */
        SINGLE_URL,
        /** Cookieやサーバー側の状態を変えるPOSTがあり、他サイトからの送信を拒否する(CrossSiteRequestGuard)。 */
        CROSS_SITE_GUARD
    }

    private final String segment;
    private final Set<Treatment> treatments;
    private final List<String> sitemapPaths;

    SiteSection(String segment, Set<Treatment> treatments, String... sitemapPaths) {
        this.segment = segment;
        this.treatments = treatments;
        this.sitemapPaths = List.of(sitemapPaths);
    }

    /** パスの最初の区切りが一致する種類。"/" と "" はトップページ。 */
    public static boolean has(String path, Treatment treatment) {
        String segment = firstSegment(path);
        return Arrays.stream(values()).anyMatch(section -> section.segment.equals(segment)
                && section.treatments.contains(treatment));
    }

    /** その扱いの画面のパスのパターン(InterceptorRegistry#addPathPatterns に渡す。/x/** は /x にも当たる)。 */
    public static String[] pathPatterns(Treatment treatment) {
        return Arrays.stream(values())
                .filter(section -> section.treatments.contains(treatment))
                .map(section -> {
                    // トップページの "/**" はすべてのパスに当たってしまう。
                    if (section.segment.isEmpty()) {
                        throw new IllegalStateException("the top page cannot be a path pattern: " + treatment);
                    }
                    return "/" + section.segment + "/**";
                })
                .toArray(String[]::new);
    }

    /** sitemapに載せる、中身が決まった画面(カード詳細や日ごとの画面のように一覧から作るものは除く)。 */
    public static Stream<String> sitemapPaths() {
        return Arrays.stream(values()).flatMap(section -> section.sitemapPaths.stream());
    }

    static String firstSegment(String path) {
        String trimmed = path.startsWith("/") ? path.substring(1) : path;
        int end = trimmed.indexOf('/');
        return end < 0 ? trimmed : trimmed.substring(0, end);
    }
}
