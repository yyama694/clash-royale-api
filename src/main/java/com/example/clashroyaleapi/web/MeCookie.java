package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.util.Optional;

/**
 * 「これは自分」で登録したプレイヤーのタグ(先頭の"#"なし)のCookie。トップページの一番上に、その人の今の成績を出すために使う。
 * 値はタグだけ(名前は持たない。トップページは公式APIから今の名前を取る)。形式に合わない値は無かったものとして扱う
 * (Cookieは利用者側で書き換えられるが、影響はその人の画面だけのため)。
 */
@Component
public class MeCookie {

    static final String NAME = "me";
    private static final Duration MAX_AGE = Duration.ofDays(365);

    public Optional<String> read(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, NAME);
        return Optional.ofNullable(cookie).map(Cookie::getValue).filter(Tags::isPathSegment);
    }

    public void write(HttpServletRequest request, HttpServletResponse response, String pathTag) {
        SiteCookies.write(request, response, NAME, pathTag, MAX_AGE);
    }

    public void clear(HttpServletRequest request, HttpServletResponse response) {
        SiteCookies.clear(request, response, NAME);
    }
}
