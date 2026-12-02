package com.example.clashroyaleapi.web;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SiteCookiesTest {

    @Test
    void どのCookieもJSから読めずLaxで_HTTPSのときだけSecureにする() {
        MockHttpServletRequest https = new MockHttpServletRequest();
        https.setSecure(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SiteCookies.write(https, response, "me", "2ABC123", Duration.ofDays(365));

        Cookie cookie = response.getCookie("me");
        assertEquals("2ABC123", cookie.getValue());
        assertEquals("/", cookie.getPath());
        assertEquals(365 * 24 * 60 * 60, cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.getSecure());
        assertEquals("Lax", cookie.getAttribute("SameSite"));

        MockHttpServletResponse local = new MockHttpServletResponse();
        SiteCookies.write(new MockHttpServletRequest(), local, "me", "2ABC123", Duration.ofDays(1));
        assertFalse(local.getCookie("me").getSecure());
    }

    @Test
    void 消すときは同じ名前で期限0にする() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        SiteCookies.clear(new MockHttpServletRequest(), response, "me");

        assertEquals(0, response.getCookie("me").getMaxAge());
        assertEquals("", response.getCookie("me").getValue());
    }
}
