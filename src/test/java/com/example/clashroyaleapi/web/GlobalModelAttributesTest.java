package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.web.view.NavItemView;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalModelAttributesTest {

    private final GlobalModelAttributes attributes = new GlobalModelAttributes(new PlayerIndexProperties("data", false));

    @Test
    void クエリが無ければパスだけを返す() {
        assertEquals("/ranking", attributes.currentUri(request("/ranking", null)));
    }

    @Test
    void langだけを取り除き他のクエリは残す() {
        assertEquals("/clan/ABC?sortBy=name&sortDir=desc",
                attributes.currentUri(request("/clan/ABC", "sortBy=name&lang=en&sortDir=desc")));
    }

    @Test
    void langしか無ければパスだけを返す() {
        assertEquals("/", attributes.currentUri(request("/", "lang=ja")));
    }

    @Test
    void 名前がlangで始まる別のパラメータは取り除かない() {
        assertEquals("/?language=x", attributes.currentUri(request("/", "language=x&lang=en")));
    }

    @Test
    void エラー画面では転送前のURLを返す() {
        MockHttpServletRequest request = request("/error", "x=1&lang=en");
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/nonexistent");

        assertEquals("/nonexistent?x=1", attributes.currentUri(request));
    }

    @Test
    void 流入元タグのfromも取り除く() {
        assertEquals("/decks?card=26000021",
                attributes.currentUri(request("/decks", "from=x&card=26000021&lang=ja")));
        assertEquals("/player/ABC", attributes.currentUri(request("/player/ABC", "lang=ja&from=xreply")));
    }

    @Test
    void 正規URLはfromを除き対応言語のlangだけを残す() {
        assertEquals("http://localhost/decks?card=26000021&lang=ja",
                attributes.canonicalUrl(request("/decks", "from=x&card=26000021&lang=ja")));
        assertEquals("http://localhost/card/26000021", attributes.canonicalUrl(request("/card/26000021", "from=share")));
        assertEquals("http://localhost/", attributes.canonicalUrl(request("/", "lang=xx")));
    }

    @Test
    void プレイヤーとクランの正規URLには言語を付けない() {
        assertEquals("http://localhost/player/ABC",
                attributes.canonicalUrl(request("/player/ABC", "lang=es&from=xreply")));
        assertEquals("http://localhost/player/ABC/battles/20261229T010203.000Z",
                attributes.canonicalUrl(request("/player/ABC/battles/20261229T010203.000Z", "lang=ja")));
        assertEquals("http://localhost/clan/ABC", attributes.canonicalUrl(request("/clan/ABC", "lang=ja")));
        assertTrue(attributes.singleUrl(request("/player/ABC", null)));
        assertTrue(attributes.singleUrl(request("/clan/ABC", null)));
        assertFalse(attributes.singleUrl(request("/card/26000021", null)));
        assertFalse(attributes.singleUrl(request("/", null)));
    }

    /** Xはカードの文をog:urlのページから作るので、落とすと日本語で貼ったリンクのカードが英語になる。 */
    @Test
    void プレイヤーとクランでもog_urlには言語を残す() {
        assertEquals("http://localhost/player/ABC?lang=ja",
                attributes.ogUrl(request("/player/ABC", "lang=ja&from=x")));
        assertEquals("http://localhost/clan/ABC?lang=ja&v=1015",
                attributes.ogUrl(request("/clan/ABC", "lang=ja&from=x&v=1015")));
    }

    @Test
    void 検索エンジン向けのURLと正規URLからは並べ替えとお知らせのクエリも除く() {
        MockHttpServletRequest sorted = request("/clan/ABC", "sortBy=lastSeen&sortDir=asc&lang=ja");
        assertEquals("/clan/ABC", attributes.pageUri(sorted));
        assertEquals("http://localhost/clan/ABC", attributes.canonicalUrl(sorted));
        // 言語切替のリンクでは並べ替えを保つ。
        assertEquals("/clan/ABC?sortBy=lastSeen&sortDir=asc", attributes.currentUri(sorted));

        assertEquals("/player/ABC", attributes.pageUri(request("/player/ABC", "favoriteLimit")));
        assertEquals("/decks?card=26000021&page=2",
                attributes.pageUri(request("/decks", "card=26000021&page=2&from=x")));
        assertEquals("/ranking?country=57000122", attributes.pageUri(request("/ranking", "country=57000122")));
    }

    @Test
    void カードの版vはog_urlにだけ残す() {
        MockHttpServletRequest request = request("/ranking/players/movements", "lang=ja&from=x&v=1015");
        assertEquals("http://localhost/ranking/players/movements?lang=ja", attributes.canonicalUrl(request));
        assertEquals("/ranking/players/movements", attributes.currentUri(request));
        assertEquals("http://localhost/ranking/players/movements?lang=ja&v=1015", attributes.ogUrl(request));
        assertEquals("http://localhost/decks?card=26000021&v=a1",
                attributes.ogUrl(request("/decks", "v=a1&card=26000021")));
    }

    @Test
    void カードの版が無いか不正な値ならog_urlは正規URLと同じ() {
        assertEquals("http://localhost/?lang=ja", attributes.ogUrl(request("/", "lang=ja&from=x")));
        assertEquals("http://localhost/", attributes.ogUrl(request("/", "v=%3Cscript%3E")));
    }

    @Test
    void 言語メニューのsetlangも取り除く() {
        assertEquals("/clan/ABC?sortBy=name", attributes.currentUri(request("/clan/ABC", "sortBy=name&setlang=ja")));
    }

    @Test
    void OGPの言語は地域付きで書き_他の対応言語を代わりの言語として並べる() {
        assertEquals("ja_JP", attributes.ogLocale(Locale.JAPANESE));
        assertEquals("pt_BR", attributes.ogLocale(Locale.forLanguageTag("pt")));
        List<String> alternates = attributes.ogLocaleAlternates(Locale.JAPANESE);
        assertEquals(SupportedLanguages.SUPPORTED.size() - 1, alternates.size());
        assertTrue(alternates.contains("en_US"));
        assertFalse(alternates.contains("ja_JP"));
    }

    @Test
    void エラー画面のメニューでは転送前のURLの項目を今いる画面にする() {
        MockHttpServletRequest request = request("/error", "card=x");
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/decks/popular");

        assertEquals(List.of("popularDecks"), attributes.navMenu(request).groups().stream()
                .flatMap(group -> group.items().stream())
                .filter(item -> item.ariaCurrent() != null)
                .map(NavItemView::key)
                .toList());
    }

    @Test
    void エラー画面には正規URLとog_urlを付けない() {
        MockHttpServletRequest request = request("/error", null);
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/nonexistent");

        assertNull(attributes.canonicalUrl(request));
        assertNull(attributes.ogUrl(request));
    }

    @Test
    void エラー画面でも転送前のURLがプレイヤーなら言語のURLを見せない() {
        MockHttpServletRequest request = request("/error", "lang=ja");
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/player/ZZZ");

        assertTrue(attributes.singleUrl(request));
    }

    /** @ExceptionHandler の画面には @ModelAttribute が効かないので、足した値をエラー画面に詰め忘れないように。 */
    @Test
    void エラー画面には正規URLとog_url以外の共通の値をすべて詰める() {
        Model model = new ExtendedModelMap();
        attributes.addToErrorPage(model, request("/player/ZZZ", "lang=en"), Locale.JAPANESE);

        Set<String> expected = Arrays.stream(GlobalModelAttributes.class.getMethods())
                .map(method -> method.getAnnotation(ModelAttribute.class))
                .filter(Objects::nonNull)
                .map(ModelAttribute::value)
                .filter(name -> !GlobalModelAttributes.NOT_ON_ERROR_PAGE.contains(name))
                .collect(Collectors.toSet());
        assertEquals(expected, model.asMap().keySet());
        assertEquals("ja_JP", model.getAttribute("ogLocale"));
    }

    private static MockHttpServletRequest request(String uri, String query) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setQueryString(query);
        if (query != null) {
            for (String pair : query.split("&")) {
                String[] keyValue = pair.split("=", 2);
                request.addParameter(keyValue[0], keyValue.length > 1 ? keyValue[1] : "");
            }
        }
        return request;
    }
}
