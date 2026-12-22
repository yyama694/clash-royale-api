package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.HumanCheckProperties;
import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.config.WebConfig;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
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

        ResponseEntity<Void> result = controller.save("ko", request, response);

        assertEquals(204, result.getStatusCode().value());
        assertEquals("ko", response.getCookie(WebConstants.LANGUAGE_PARAM).getValue());
        assertTrue(response.getCookie(WebConstants.LANGUAGE_PARAM).isHttpOnly());
    }

    @Test
    void 対応外の言語と空の値は保存しない() {
        for (String lang : new String[] {"pl", "", null}) {
            MockHttpServletResponse response = new MockHttpServletResponse();

            ResponseEntity<Void> result = controller.save(lang, new MockHttpServletRequest("POST", "/language"),
                    response);

            assertEquals(400, result.getStatusCode().value(), lang);
            assertNull(response.getCookie(WebConstants.LANGUAGE_PARAM), lang);
        }
    }
}
