package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.client.Tags;
import com.example.clashroyaleapi.client.exception.ApiAccessDeniedException;
import com.example.clashroyaleapi.client.exception.ApiMaintenanceException;
import com.example.clashroyaleapi.client.exception.ApiRateLimitException;
import com.example.clashroyaleapi.client.exception.ApiUnavailableException;
import com.example.clashroyaleapi.client.exception.BattleNotFoundException;
import com.example.clashroyaleapi.client.exception.CardNotFoundException;
import com.example.clashroyaleapi.client.exception.ClashRoyaleApiException;
import com.example.clashroyaleapi.client.exception.PlayerNotFoundException;
import com.example.clashroyaleapi.client.exception.ResourceNotFoundException;
import com.example.clashroyaleapi.service.WorldRankMarkService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * エラー画面の組み立てを1箇所に集約する。
 * 表示文言は例外が持つメッセージキーから決まるため、原因(404/403/429/通信エラー)ごとに自然に出し分けられる。
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // @ExceptionHandler には @ControllerAdvice の @ModelAttribute が適用されないため、
    // 全画面共通の属性(言語切替リンク・hreflang・検索フォームの文言が使う)を GlobalModelAttributes に詰めてもらう。
    private final GlobalModelAttributes modelAttributes;
    private final WorldRankMarkService worldRankMarkService;
    private final ViewMapper viewMapper;

    public GlobalExceptionHandler(GlobalModelAttributes modelAttributes, WorldRankMarkService worldRankMarkService,
            ViewMapper viewMapper) {
        this.modelAttributes = modelAttributes;
        this.worldRankMarkService = worldRankMarkService;
        this.viewMapper = viewMapper;
    }

    @ExceptionHandler(ClashRoyaleApiException.class)
    public String handleApiError(ClashRoyaleApiException e, Model model, HttpServletRequest request,
            HttpServletResponse response) {
        HttpStatus status = statusOf(e);
        if (e instanceof ApiMaintenanceException) {
            // 原因が分かっている上、メンテナンス中は全リクエストが失敗するため、スタックトレースでログを埋めない。
            log.info("Clash Royale API is in maintenance: {}", request.getRequestURI());
        } else if (status.is5xxServerError()) {
            log.warn("Clash Royale API call failed: {}", e.getMessage(), e);
        }
        response.setStatus(status.value());
        model.addAttribute("errorKey", e.messageKey());
        // 「見つからない」は利用者の入力の問題でシステム障害ではないため、画面では赤いエラー表示にせず再検索を促す。
        model.addAttribute("notFound", status == HttpStatus.NOT_FOUND);
        // 期限切れの対戦詳細は行き止まりにせず、その人の最近の対戦へ案内する(AIの回答のリンクから開かれることが多い)。
        if (e instanceof BattleNotFoundException battle) {
            model.addAttribute("battlePlayerPathTag", Tags.toPathSegment(battle.playerTag()));
        }
        // 世界ランキングに載ったことのあるタグは打ち間違いではない(名前のリンクから開かれる)ので、タグの確かめ直しを促さない。
        if (e instanceof PlayerNotFoundException missing) {
            worldRankMarkService.markOf(missing.playerTag()).ifPresent(mark -> model.addAttribute("errorMessage",
                    viewMapper.toMissingPlayerMessage(mark, RequestContextUtils.getLocale(request))));
        }
        return errorView(model, request);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public String handleBadRequest(Exception e, Model model, HttpServletRequest request,
            HttpServletResponse response) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("errorKey", "error.badRequest");
        return errorView(model, request);
    }

    /** 正規の画面からは起きないため、利用者向けには「リクエストが正しくない」とだけ出す。誤判定に気づけるようログは残す。 */
    @ExceptionHandler(CrossSiteRequestException.class)
    public String handleCrossSiteRequest(CrossSiteRequestException e, Model model, HttpServletRequest request,
            HttpServletResponse response) {
        log.info("rejected cross-site request: {}", e.getMessage());
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("errorKey", "error.badRequest");
        return errorView(model, request);
    }

    private String errorView(Model model, HttpServletRequest request) {
        modelAttributes.addToErrorPage(model, request, RequestContextUtils.getLocale(request));
        return "error";
    }

    // 例外の種類はsealedで決まっているので、種類を足すとここがコンパイルエラーになって振り分けの足し忘れに気付ける。
    static HttpStatus statusOf(ClashRoyaleApiException e) {
        return switch (e) {
            case ResourceNotFoundException notFound -> HttpStatus.NOT_FOUND;
            case BattleNotFoundException notFound -> HttpStatus.NOT_FOUND;
            case CardNotFoundException notFound -> HttpStatus.NOT_FOUND;
            case ApiRateLimitException rateLimit -> HttpStatus.TOO_MANY_REQUESTS;
            // 403は公式APIのIP許可リスト起因、つまりこちら側の設定不備なので利用者には5xxとして見せる。
            case ApiAccessDeniedException accessDenied -> HttpStatus.SERVICE_UNAVAILABLE;
            case ApiUnavailableException unavailable -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }
}
