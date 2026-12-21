package com.example.clashroyaleapi.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * ?lang=xx で開いた画面では、sitemapに載せている画面(SiteSection の SITEMAP。カード・デッキ・ランキングなど)へのリンクにも
 * ?lang=xx を付ける。サイト内のリンクは言語の無いURLで、言語メニュー(2026-12-21までは setlang(nofollow))は
 * 今の画面の各言語の版だけなので、検索エンジンは別の画面の言語の版をhreflangとsitemapでしか知れない。Googleはsitemapを
 * 読まず、2026-11-28に解説を載せたカード詳細の日本語・英語の版が「Googleに認識されていません」だった。
 * プレイヤー・クランの画面には付けない。たどれる言語の版を増やすと、巡回と公式APIの呼び出しが増えるため
 * (2026-11-28にユーザーが決定)。
 * テンプレートの @{...} のリンクは response.encodeURL を通るので、そこで足す。テンプレートで lang=${null} と書くと
 * 「?lang=」が残り、言語の無いURLと別のURLになってしまう。
 */
@Component
public class LanguageLinkFilter extends OncePerRequestFilter {

    private static final Set<String> LANGUAGE_PARAMS = Set.of(WebConstants.LANGUAGE_PARAM,
            WebConstants.SAVE_LANGUAGE_PARAM);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Locale> language = SupportedLanguages.fromParameter(
                request.getParameter(WebConstants.LANGUAGE_PARAM));
        if (language.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        String code = language.get().getLanguage();
        chain.doFilter(request, new HttpServletResponseWrapper(response) {
            @Override
            public String encodeURL(String url) {
                return super.encodeURL(withLanguage(url, code));
            }
        });
    }

    /**
     * サイト内のパス(/ で始まるもの)だけに付ける。hreflang・x-defaultは絶対URLで作っていて、言語を足すと
     * 中身と食い違うので触らない。言語を指定済みのリンク(言語メニューの lang・古い setlang)もそのまま。
     */
    static String withLanguage(String url, String code) {
        if (url == null || !url.startsWith("/") || url.startsWith("//")
                || !SiteSection.has(Urls.path(url), SiteSection.Treatment.SITEMAP)
                || Urls.paramNames(Urls.query(url)).anyMatch(LANGUAGE_PARAMS::contains)) {
            return url;
        }
        return Urls.withParam(url, WebConstants.LANGUAGE_PARAM, code);
    }
}
