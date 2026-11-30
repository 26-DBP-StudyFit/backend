package com.DBP.StudyFit.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.exception.NotTeamMemberException;
import com.DBP.StudyFit.manager.ActivityManager;
import com.DBP.StudyFit.manager.TeamManager;

/**
 * UC-D-10 개인 활동 점수·지표 조회 (FR-D-06).
 *
 *  GET /activity/score?teamId=   로그인 사용자의 출석률·목표 달성률·활동 점수 (팀원)
 *
 * 처리 순서: 팀원 확인(TeamManager.validateMember) → 지표 계산(ActivityManager).
 * 지표는 항상 세션의 로그인 사용자 본인 것만 계산한다 (다른 회원 ID 를 요청으로 받지 않는다).
 * 계산할 수 없는 지표는 metrics 안에서 null(미집계)이고, 이유는 message 로 안내한다.
 *
 * [Spring 사용 부분] @Controller, @RequestMapping, @GetMapping, @RequestParam,
 *                    @SessionAttribute, @ExceptionHandler (기본 MVC 기능만 사용)
 */
@Controller
@RequestMapping("/activity")
public class ActivityController {

    /** 로그인 처리(UC-A-03)가 세션에 User 를 저장하는 키 */
    private static final String SESSION_USER = "loginUser";
    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private static final Logger log = LoggerFactory.getLogger(ActivityController.class);

    private final TeamManager teamManager;
    private final ActivityManager activityManager;

    public ActivityController(TeamManager teamManager, ActivityManager activityManager) {
        this.teamManager = teamManager;
        this.activityManager = activityManager;
    }

    // ---------------------------------------------------------------- 활동 점수·지표 조회

    @GetMapping("/score")
    public String score(@RequestParam Integer teamId,
                        @SessionAttribute(name = SESSION_USER, required = false) User user,
                        Model model) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        teamManager.validateMember(teamId, userId);
        ActivityMetrics metrics = activityManager.calculateActivityMetrics(teamId, userId);

        model.addAttribute("teamId", teamId);
        model.addAttribute("metrics", metrics);
        // 데이터 부족: 미집계 지표가 있을 때만 안내문을 전달한다 (모두 계산됐으면 message 없음).
        String message = activityManager.getShortageMessage(metrics);
        if (message != null) {
            model.addAttribute("message", message);
        }
        return "activity/score";
    }

    // ---------------------------------------------------------------- 예외 처리

    @ExceptionHandler(NotTeamMemberException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleNotTeamMember(NotTeamMemberException e, Model model) {
        model.addAttribute("message", e.getMessage());
        model.addAttribute("backUri", "/main");
        return "error/message";
    }

    /** 조회·계산 중 DB 오류. SQL 상세는 노출하지 않는다. */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleDbFailure(IllegalStateException e, Model model) {
        log.error("활동 지표 처리 중 DB 오류", e);
        model.addAttribute("message", "처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        model.addAttribute("backUri", "/main");
        return "error/message";
    }
}