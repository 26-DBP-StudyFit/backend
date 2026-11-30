package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.RecommendationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import java.sql.SQLException;

@Controller
@RequestMapping("/recommendations/teams")
public class TeamRecommendationController {
    private static final Logger log = LoggerFactory.getLogger(TeamRecommendationController.class);
    private static final String FORM_PATH = "/recommendations/teams/form";
    private static final String VIEW = "recommendation/recommendationList";

    private final RecommendationManager recommendationManager;

    public TeamRecommendationController(RecommendationManager recommendationManager) {
        this.recommendationManager = recommendationManager;
    }

    @GetMapping("/form")
    public String showRecommendationForm(
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user,
            Model model) throws SQLException {
        if (user == null) {
            return "redirect:/user/login";
        }

        RecommendationManager.Page page = recommendationManager.latestPage(user.getUserId());
        model.addAttribute("studyType", page.studyType());
        model.addAttribute("recommendation", page.recommendation());
        model.addAttribute("recommendedTeams", page.teams());
        return VIEW;
    }

    @PostMapping
    public RedirectView recommendTeams(
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user,
            @RequestParam(name = "activityHistoryApplied", defaultValue = "false") boolean activityHistoryApplied,
            RedirectAttributes flash) {
        if (user == null) {
            return seeOther("/user/login");
        }

        try {
            switch (recommendationManager.recommendTeams(user.getUserId(), activityHistoryApplied)) {
                case SURVEY_REQUIRED -> flash.addFlashAttribute("message",
                        "스터디 타입 검사를 먼저 완료해 주세요.");
                case NO_MATCHES -> flash.addFlashAttribute("message",
                        "지금 추천할 수 있는 팀이 없어요.");
                case SAVED -> { }
            }
        } catch (SQLException | RuntimeException failure) {
            log.error("팀 추천 처리 실패. memberId={}", user.getUserId(), failure);
            flash.addFlashAttribute("errorMessage",
                    "추천 처리 중 오류가 발생했어요. 최근 저장 결과를 확인해 주세요.");
        }
        return seeOther(FORM_PATH);
    }

    @ExceptionHandler(SQLException.class)
    public ModelAndView handleLookupFailure(SQLException failure) {
        log.error("저장된 팀 추천 조회 실패", failure);
        ModelAndView view = new ModelAndView(VIEW);
        view.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        view.addObject("loadFailed", true);
        view.addObject("errorMessage", "저장된 추천을 불러오지 못했어요. 잠시 후 다시 시도해 주세요.");
        return view;
    }

    private RedirectView seeOther(String path) {
        RedirectView view = new RedirectView(path, true);
        view.setStatusCode(HttpStatus.SEE_OTHER);
        view.setExposeModelAttributes(false);
        return view;
    }
}
