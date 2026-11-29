package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.RecommendationTeamRow;
import com.DBP.StudyFit.manager.RecommendationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class RecommendationDetailController {
    private static final Logger log = LoggerFactory.getLogger(RecommendationDetailController.class);
    private static final Map<String, String> CRITERION_LABELS = Map.of(
            "STUDY_TIME", "선호 학습 시간",
            "STUDY_METHOD", "학습 방식",
            "PLANNING_STYLE", "계획 성향",
            "COMMUNICATION_STYLE", "소통 빈도",
            "STUDY_INTENSITY", "학습 강도",
            "ACTIVITY_MODE", "활동 방식",
            "PREFERRED_DAY", "선호 요일",
            "PREFERRED_TIME", "선호 시간",
            "ACTIVITY_HISTORY", "활동 이력 적합도");

    private final RecommendationManager recommendationManager;

    public RecommendationDetailController(RecommendationManager recommendationManager) {
        this.recommendationManager = recommendationManager;
    }

    @GetMapping("/recommendations/{recommendationId}/teams/{teamId}")
    public String showRecommendationDetail(
            @PathVariable("recommendationId") int recommendationId,
            @PathVariable("teamId") int teamId,
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user,
            Model model) throws SQLException {
        if (user == null) {
            return "redirect:/user/login";
        }

        RecommendationTeamRow team = recommendationManager
                .getMatchResult(user.getUserId(), recommendationId, teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        MatchResult result = team.getResult();
        Map<String, String> labels = new LinkedHashMap<>();
        for (CriterionScore criterion : result.getCriterionScores()) {
            String code = criterion.getCriterionCode();
            labels.put(code, CRITERION_LABELS.getOrDefault(code, code));
        }

        model.addAttribute("matchResult", result);
        model.addAttribute("criterionScores", result.getCriterionScores());
        model.addAttribute("criterionLabels", labels);
        model.addAttribute("recommendedTeam", team);
        return "recommendation/recommendationDetail";
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<Void> handleLookupFailure(SQLException failure) {
        log.error("저장된 팀 추천 상세 조회 실패", failure);
        return ResponseEntity.internalServerError().build();
    }
}
