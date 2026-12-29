package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.HumanCheckProperties;
import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.config.WebConfig;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageControllerTest {

    private static final PlayerIndexProperties PLAYER_INDEX = new PlayerIndexProperties("data", false);

    private final LocaleResolver localeResolver = new WebConfig(new GlobalModelAttributes(PLAYER_INDEX),
            new HumanCheckProperties(true, true, 10, true), PLAYER_INDEX, new StaticMessageSource()).localeResolver();
    private final LanguageController controller = new LanguageController(localeResolver);

    @Test
    void 選んだ言語をCookieに保存する() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/language");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ResponseEntity<Void> result = controller.save("ko", null, request, response);

        assertEquals(204, result.getStatusCode().value());
        assertEquals("ko", response.getCookie(WebConstants.LANGUAGE_PARAM).getValue());
        assertTrue(response.getCookie(WebConstants.LANGUAGE_PARAM).isHttpOnly());
    }

    @Test
    void フォームで送られたときは保存して元の画面へ戻す() {
        for (String to : new String[] {"/", "/player/2LC0Q90VJ", "/player/search?q=%E3%83%AA", "/player/search?q=100%"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();

            ResponseEntity<Void> result = controller.save("ja", to, new MockHttpServletRequest("POST", "/language"),
                    response);

            assertEquals(303, result.getStatusCode().value(), to);
            assertEquals(to, result.getHeaders().getFirst(HttpHeaders.LOCATION));
            assertEquals("ja", response.getCookie(WebConstants.LANGUAGE_PARAM).getValue());
        }
    }

    @Test
    void 戻り先がほかのサイトになりうるときは転送しない() {
        for (String to : new String[] {"", "https://evil.example/", "//evil.example", "/\\evil.example",
                "/a\r\nSet-Cookie: x=1", "player/ABC"}) {
            ResponseEntity<Void> result = controller.save("ja", to, new MockHttpServletRequest("POST", "/language"),
                    new MockHttpServletResponse());

            assertEquals(204, result.getStatusCode().value(), to);
            assertNull(result.getHeaders().getFirst(HttpHeaders.LOCATION), to);
        }
    }

    @Test
    void 対応外の言語と空の値は保存しない() {
        for (String lang : new String[] {"pl", "", null}) {
            MockHttpServletResponse response = new MockHttpServletResponse();

            ResponseEntity<Void> result = controller.save(lang, "/", new MockHttpServletRequest("POST", "/language"),
                    response);

            assertEquals(400, result.getStatusCode().value(), lang);
            assertNull(response.getCookie(WebConstants.LANGUAGE_PARAM), lang);
        }
    }
}
