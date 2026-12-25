package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.exception.ApiMaintenanceException;
import com.example.clashroyaleapi.client.exception.PlayerNotFoundException;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.config.PlayerIndexProperties;
import com.example.clashroyaleapi.domain.WorldRankMark;
import com.example.clashroyaleapi.service.WorldRankMarkService;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final WorldRankMarkService worldRankMarkService = mock(WorldRankMarkService.class);
    private final ViewMapper viewMapper = mock(ViewMapper.class);
    private final GlobalExceptionHandler handler = handler(false);

    private GlobalExceptionHandler handler(boolean nameSearchEnabled) {
        return new GlobalExceptionHandler(
                new GlobalModelAttributes(new PlayerIndexProperties("data", nameSearchEnabled)), worldRankMarkService,
                viewMapper);
    }

    /**
     * @ExceptionHandler には @ControllerAdvice の @ModelAttribute が適用されない。
     * 属性が無いままだとテンプレートのhreflangがnull同士の連結で500になるため、ハンドラ側で詰めていることを確かめる。
     */
    @Test
    void エラー画面にも全画面共通の属性を詰める() {
        Model model = new ExtendedModelMap();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/player/ZZZ");
        request.setQueryString("lang=en");

        String view = handler.handleApiError(new ResourceNotFoundException("not found", null), model, request,
                new MockHttpServletResponse());

        assertEquals("error", view);
        assertEquals("/player/ZZZ", model.getAttribute("currentUri"));
        assertEquals("http://localhost", model.getAttribute("siteBaseUrl"));
    }

    /** タグを打ち間違えた人に、その場で名前から探せることを伝えるため(フォームの文言がこの属性で切り替わる)。 */
    @Test
    void 見つからない画面の検索フォームにも名前検索の設定を渡す() {
        when(worldRankMarkService.markOf(any())).thenReturn(Optional.empty());
        Model model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler(true).handleApiError(new PlayerNotFoundException("ZZZ", "not found", null), model,
                new MockHttpServletRequest("GET", "/player/ZZZ"), response);

        assertEquals(404, response.getStatus());
        assertEquals(true, model.getAttribute("nameSearchEnabled"));
        assertEquals(true, model.getAttribute("notFound"));
        assertEquals("error.playerNotFound", model.getAttribute("errorKey"));
        assertNull(model.getAttribute("errorMessage"));
    }

    /** ランキングの動きなどの名前のリンクから開かれる。タグは正しいので「タグを確認して」とは言わない。 */
    @Test
    void 世界ランキングに載ったことのあるプレイヤーが見つからなければ順位を添えた文にする() {
        WorldRankMark mark = new WorldRankMark(2, null);
        when(worldRankMarkService.markOf("QQCP8YQ9J")).thenReturn(Optional.of(mark));
        when(viewMapper.toMissingPlayerMessage(eq(mark), any())).thenReturn("世界2位だった人");
        Model model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handleApiError(new PlayerNotFoundException("QQCP8YQ9J", "not found", null), model,
                new MockHttpServletRequest("GET", "/player/QQCP8YQ9J"), response);

        assertEquals(404, response.getStatus());
        assertEquals("世界2位だった人", model.getAttribute("errorMessage"));
        assertEquals(true, model.getAttribute("notFound"));
    }

    @Test
    void メンテナンス中は503でメンテナンスの文言を出す() {
        Model model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handleApiError(new ApiMaintenanceException("in maintenance", null), model,
                new MockHttpServletRequest("GET", "/clan/YRPY9VQV"), response);

        assertEquals(503, response.getStatus());
        assertEquals("error.maintenance", model.getAttribute("errorKey"));
        assertEquals(false, model.getAttribute("notFound"));
    }

    @Test
    void 他サイトからのPOSTは403で不正なリクエストの文言を出す() {
        Model model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        String view = handler.handleCrossSiteRequest(new CrossSiteRequestException("POST /favorites/players/AAA"),
                model, new MockHttpServletRequest("POST", "/favorites/players/AAA"), response);

        assertEquals("error", view);
        assertEquals(403, response.getStatus());
        assertEquals("error.badRequest", model.getAttribute("errorKey"));
    }
}
