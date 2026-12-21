package com.example.clashroyaleapi.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;
import java.util.Optional;

/**
 * 言語メニューと言語の提案で選んだ言語をCookieに保存する。リンクそのものは ?lang=xx(その画面の表示だけ)で、
 * 押したときに画面のJSがここへ送る(言語のCookieは HttpOnly で、JSからは書けないため)。
 * 以前はリンクを ?setlang=xx にしてサーバーが保存して転送していたが、検索エンジンがリンクをたどり、Googleの巡回の
 * 約9%がその転送に使われていた(2026-11-29のSEOのレビュー)。古い ?setlang= のURLは LanguageInterceptor が受ける。
 * 他サイトからの書き換え(CSRF)は CrossSiteRequestGuard がここに届く前に拒否する。
 */
@RestController
public class LanguageController {

    private final LocaleResolver localeResolver;

    public LanguageController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @PostMapping("/language")
    public ResponseEntity<Void> save(@RequestParam(name = WebConstants.LANGUAGE_PARAM, required = false) String lang,
            HttpServletRequest request, HttpServletResponse response) {
        Optional<Locale> language = SupportedLanguages.fromParameter(lang);
        if (language.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        localeResolver.setLocale(request, response, language.get());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
