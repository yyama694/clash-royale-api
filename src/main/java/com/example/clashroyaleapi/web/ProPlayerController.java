package com.example.clashroyaleapi.web;

import com.example.clashroyaleapi.service.ProPlayerService;
import com.example.clashroyaleapi.web.view.ProPlayerView;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Controller
public class ProPlayerController {

    private final ProPlayerService proPlayerService;
    private final ViewMapper viewMapper;
    private final PageSummaries pageSummaries;

    public ProPlayerController(ProPlayerService proPlayerService, ViewMapper viewMapper, PageSummaries pageSummaries) {
        this.proPlayerService = proPlayerService;
        this.viewMapper = viewMapper;
        this.pageSummaries = pageSummaries;
    }

    @GetMapping("/pros")
    public String pros(Model model, Locale locale, HttpServletResponse response) {
        model.addAttribute("pageTitle", pageSummaries.prosTitle(locale));
        Optional<List<ProPlayerService.Entry>> current = proPlayerService.current();
        if (current.isEmpty()) {
            // 200で返すと、一覧の無い画面が検索エンジンに登録されうる。503なら登録済みの内容を残したまま、後で来直す。
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            response.setHeader(HttpHeaders.RETRY_AFTER, "60");
            return "pros";
        }
        List<ProPlayerView> pros = viewMapper.toProPlayers(current.get(), locale);
        model.addAttribute("pros", pros);
        model.addAttribute("pageDescription", pageSummaries.prosSummary(pros, locale));
        return "pros";
    }
}
