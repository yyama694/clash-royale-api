package com.example.clashroyaleapi.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Duration;

/**
 * このサイトのCookieの属性を1か所で決める(Cookieごとに書くと、Secure・SameSiteの有無が揃わなくなる)。
 * どれも Path=/・HttpOnly(JSからは読まない)・SameSite=Lax で、HTTPSで来たときは Secure も付ける
 * (本番はApacheがHTTPSで受けて X-Forwarded-Proto で伝える。ローカルのHTTPでは付けない)。
 * SameSite=Lax は他サイトからのPOSTにCookieを送らないだけで、その応答のSet-Cookieまでは止めない。
 * CSRF対策の本体は、他サイトからのPOSTを拒否する CrossSiteRequestGuard にある。
 */
public final class SiteCookies {

    private SiteCookies() {
    }

    public static void write(HttpServletRequest request, HttpServletResponse response, String name, String value,
            Duration maxAge) {
        response.addCookie(cookie(request, name, value, (int) maxAge.toSeconds()));
    }

    /** 同じ名前で期限0のCookieを返して消す。 */
    public static void clear(HttpServletRequest request, HttpServletResponse response, String name) {
        response.addCookie(cookie(request, name, "", 0));
    }

    private static Cookie cookie(HttpServletRequest request, String name, String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Lax");
        return cookie;
    }
}
