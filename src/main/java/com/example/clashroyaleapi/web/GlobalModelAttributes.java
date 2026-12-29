package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.web.view.NavMenuView;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 言語切替リンクが「今見ているページのまま言語だけ切り替える」ために、
 * 現在のURI(既存のクエリ付き、langとfromは除く)を全テンプレートに渡す。
 */
@ControllerAdvice
public class GlobalModelAttributes {

    private static final Set<String> NOT_CARRIED_PARAMS = Set.of(WebConstants.LANGUAGE_PARAM,
            WebConstants.SAVE_LANGUAGE_PARAM, WebConstants.SOURCE_PARAM, WebConstants.CARD_VERSION_PARAM);

    private static final Pattern CARD_VERSION = Pattern.compile("[A-Za-z0-9_-]{1,20}");

    private static final Set<String> NOT_FOR_SEARCH_ENGINES_PARAMS = Stream.concat(NOT_CARRIED_PARAMS.stream(),
            Stream.of("sortBy", "sortDir", "favoriteLimit")).collect(Collectors.toUnmodifiableSet());

    private final boolean nameSearchEnabled;

    public GlobalModelAttributes(PlayerIndexProperties playerIndexProperties) {
        this.nameSearchEnabled = playerIndexProperties.nameSearchEnabled();
    }

    /** プレイヤー検索フォームの文言を「タグ」か「名前またはタグ」で切り替えるため。 */
    @ModelAttribute("nameSearchEnabled")
    public boolean nameSearchEnabled() {
        return nameSearchEnabled;
    }

    /**
     * 流入元タグ(from)は最初の表示のビーコンで数え終わっているので、言語切替のリンクにも、
     * hreflang・正規URLなど検索エンジン向けのURLにも引き継がない。
     */
    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return uriWithout(request, NOT_CARRIED_PARAMS);
    }

    /**
     * 検索エンジンに示すURL(正規URL・hreflang)のもとにする、言語を除いた今の画面のURL。
     * 並べ替えと一時的なお知らせは同じ画面の見せ方の違いなので外す(クランの並べ替えのURLが、2026-10に
     * 別のページとして検索結果に載っていた)。言語切替のリンクは並べ替えを保つため currentUri を使う。
     */
    @ModelAttribute("pageUri")
    public String pageUri(HttpServletRequest request) {
        return uriWithout(request, NOT_FOR_SEARCH_ENGINES_PARAMS);
    }

    /** SNSのカード表示(OGP)の言語。ポルトガル語は訳がブラジル向けなので pt_BR のように、地域まで付けた形で書く。 */
    @ModelAttribute("ogLocale")
    public String ogLocale(Locale locale) {
        return SupportedLanguages.ogLocale(locale);
    }

    /** 同じページを他の言語でも出せること(og:locale:alternate)。 */
    @ModelAttribute("ogLocaleAlternates")
    public List<String> ogLocaleAlternates(Locale locale) {
        String current = ogLocale(locale);
        return SupportedLanguages.SUPPORTED.stream()
                .map(SupportedLanguages::ogLocale)
                .filter(alternate -> !alternate.equals(current))
                .toList();
    }

    /**
     * 検索エンジンに、言語の付かないURLを1つだけ見せる画面か(SiteSection.Treatment.SINGLE_URL)。
     * hreflangを出さず、言語メニューをURLの無いボタンにする。
     */
    @ModelAttribute("singleUrl")
    public boolean singleUrl(HttpServletRequest request) {
        return SiteSection.has(requestPath(request), SiteSection.Treatment.SINGLE_URL);
    }

    /**
     * 検索エンジンに示す正規URL(canonical)。
     * ?from=x 付きのURLがXなどに貼られて巡回されても、評価が別々のURLに割れないよう、fromを除いたURLにする。
     * 言語はhreflangの各言語のURLに合わせ、対応言語のlangが指定されていれば残す(無ければx-defaultのURL)。
     * URLを1つだけ見せる画面では、?lang= 付きで開いても言語の付かないURLにする。
     * エラー画面には出さないので null。
     */
    @ModelAttribute("canonicalUrl")
    public String canonicalUrl(HttpServletRequest request) {
        if (forwardedFromError(request) != null) {
            return null;
        }
        return singleUrl(request) ? siteBaseUrl(request) + pageUri(request) : urlInRequestedLanguage(request);
    }

    /**
     * SNSのカード表示のURL(og:url)。Xはカードの文をこのURLで作るので、正規URLと違い、対応言語のlangは必ず残す
     * (落とすと、日本語で貼ったプレイヤーのリンクのカードが英語になる)。カードの版(?v=)が付いていれば、それも足す。
     */
    @ModelAttribute("ogUrl")
    public String ogUrl(HttpServletRequest request) {
        if (forwardedFromError(request) != null) {
            return null;
        }
        String url = urlInRequestedLanguage(request);
        String version = request.getParameter(WebConstants.CARD_VERSION_PARAM);
        if (version == null || !CARD_VERSION.matcher(version).matches()) {
            return url;
        }
        return Urls.withParam(url, WebConstants.CARD_VERSION_PARAM, version);
    }

    private String urlInRequestedLanguage(HttpServletRequest request) {
        return Urls.withLanguage(siteBaseUrl(request) + pageUri(request),
                request.getParameter(WebConstants.LANGUAGE_PARAM));
    }

    @ModelAttribute("languageCodes")
    public List<String> languageCodes() {
        return SupportedLanguages.languageCodes();
    }

    /** 上部メニューの項目と、今いる画面の項目の印(aria-current)。 */
    @ModelAttribute("navMenu")
    public NavMenuView navMenu(HttpServletRequest request) {
        return NavMenu.menu(requestPath(request), request.getParameter("sort"));
    }

    /**
     * hreflang は検索エンジン向けの指定で、絶対URLでないと解釈されない。
     * 独自ドメインを取るまではアクセスされたホストをそのまま使う。
     */
    @ModelAttribute("siteBaseUrl")
    public String siteBaseUrl(HttpServletRequest request) {
        return Urls.origin(request);
    }

    /**
     * エラー画面に詰める共通の値。@ExceptionHandler の画面には @ModelAttribute が適用されないため、
     * GlobalExceptionHandler が呼ぶ。正規URLとog:url(NOT_ON_ERROR_PAGE)は、エラー画面を検索結果やSNSのカードに
     * 出さないので詰めない。@ModelAttribute を足してここに足し忘れると、GlobalModelAttributesTest が知らせる。
     */
    public void addToErrorPage(Model model, HttpServletRequest request, Locale locale) {
        model.addAttribute("nameSearchEnabled", nameSearchEnabled());
        model.addAttribute("currentUri", currentUri(request));
        model.addAttribute("pageUri", pageUri(request));
        model.addAttribute("singleUrl", singleUrl(request));
        model.addAttribute("ogLocale", ogLocale(locale));
        model.addAttribute("ogLocaleAlternates", ogLocaleAlternates(locale));
        model.addAttribute("languageCodes", languageCodes());
        model.addAttribute("navMenu", navMenu(request));
        model.addAttribute("siteBaseUrl", siteBaseUrl(request));
    }

    static final Set<String> NOT_ON_ERROR_PAGE = Set.of("canonicalUrl", "ogUrl");

    private String requestPath(HttpServletRequest request) {
        String errorUri = forwardedFromError(request);
        return errorUri != null ? errorUri : request.getRequestURI();
    }

    private String uriWithout(HttpServletRequest request, Set<String> excluded) {
        String uri = requestPath(request);
        // クエリはエラー転送でも元のリクエストのものが残るため、パスだけ差し替えれば足りる。
        String query = request.getQueryString();
        if (query == null || query.isBlank()) {
            return uri;
        }
        String kept = Urls.queryWithout(query, excluded);
        return kept.isEmpty() ? uri : uri + "?" + kept;
    }

    /**
     * エラー画面はサーブレットコンテナが /error に転送して描画するため、getRequestURI() は /error になる。
     * それだと言語切替リンクの行き先が /error?lang=... になってしまうので、転送前のURLを使う。
     */
    private String forwardedFromError(HttpServletRequest request) {
        String uri = asString(request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI));
        return uri == null || uri.isBlank() ? null : uri;
    }

    private String asString(Object value) {
        return value instanceof String text ? text : null;
    }
}
