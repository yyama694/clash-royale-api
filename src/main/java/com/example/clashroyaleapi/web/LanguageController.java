package com.example.clashroyaleapi.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 言語メニューと言語の提案で選んだ言語をCookieに保存する。押したときに画面のJSがここへ送り、画面を開き直す
 * (言語のCookieは HttpOnly で、JSからは書けないため)。リンクそのものは ?lang=xx(その画面の表示だけ)。
 * プレイヤー・クランの画面では、言語ごとのURLを検索エンジンに見せないよう、リンクの代わりにここへ送るボタンにする
 * (SiteSection.Treatment.SINGLE_URL)。JSが動かないときはフォームで画面ごと送られてくるので、元の画面(to)へ戻す。
 * 以前はリンクを ?setlang=xx にしてサーバーが保存して転送していたが、検索エンジンがリンクをたどり、Googleの巡回の
 * 約9%がその転送に使われていた(2026-11-29のSEOのレビュー)。古い ?setlang= のURLは LanguageInterceptor が受ける。
 * 他サイトからの書き換え(CSRF)は CrossSiteRequestGuard がここに届く前に拒否する。
 */
@RestController
public class LanguageController {

    // 戻り先は、このサイトのパスだけ(//evil.example や /\evil.example は、ブラウザがほかのサイトとして扱う)。
    private static final Pattern OWN_PATH = Pattern.compile("/(?![/\\\\])[\\x21-\\x7E]*");

    private final LocaleResolver localeResolver;

    public LanguageController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @PostMapping("/language")
    public ResponseEntity<Void> save(@RequestParam(name = WebConstants.LANGUAGE_PARAM, required = false) String lang,
            @RequestParam(required = false) String to, HttpServletRequest request, HttpServletResponse response) {
        Optional<Locale> language = SupportedLanguages.fromParameter(lang);
        if (language.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        localeResolver.setLocale(request, response, language.get());
        if (to != null && OWN_PATH.matcher(to).matches()) {
            // URI.create は、検索の言葉に % だけが混ざったURLなどで例外になるので、そのまま書く。
            return ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, to).build();
        }
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
