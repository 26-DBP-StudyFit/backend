package com.DBP.StudyFit.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.DBP.StudyFit.domain.Goal;
import com.DBP.StudyFit.domain.GoalScope;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.GoalForm;
import com.DBP.StudyFit.exception.NotTeamMemberException;
import com.DBP.StudyFit.manager.GoalManager;
import com.DBP.StudyFit.manager.TeamManager;

/**
 * UC-D-07 팀·개인 목표 조회 / UC-D-08 목표 생성·달성 여부 변경 (FR-D-04).
 *
 *  GET  /goal/list?teamId=&scope=        목표 목록 (scope: TEAM | PERSONAL, 기본 TEAM)
 *  POST /goal/create                     목표 생성 → 성공 시 /goal/list 로 redirect
 *  POST /goal/achievement                달성 여부 변경 → /goal/list 로 redirect
 *
 * 권한 확인 순서: 팀원 여부(TeamManager.validateMember) → 범위별 권한(GoalManager.validate…Permission) → 실행.
 *
 * [Spring 사용 부분] @Controller, @RequestMapping, @GetMapping, @PostMapping, @ModelAttribute,
 *                    @RequestParam, @SessionAttribute, @ExceptionHandler (기본 MVC 기능만 사용)
 */
@Controller
@RequestMapping("/goal")
public class GoalController {

    /** 로그인 처리(UC-A-03)가 세션에 User 를 저장하는 키 */
    private static final String SESSION_USER = "loginUser";
    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private static final Logger log = LoggerFactory.getLogger(GoalController.class);

    private final TeamManager teamManager;
    private final GoalManager goalManager;

    public GoalController(TeamManager teamManager, GoalManager goalManager) {
        this.teamManager = teamManager;
        this.goalManager = goalManager;
    }

    // ---------------------------------------------------------------- 목록 조회

    @GetMapping("/list")
    public String list(@RequestParam Integer teamId,
                       @RequestParam(defaultValue = "TEAM") GoalScope scope,
                       @SessionAttribute(name = SESSION_USER, required = false) User user,
                       Model model) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        teamManager.validateMember(teamId, userId);
        model.addAttribute("form", new GoalForm());
        fillListModel(model, teamId, scope, userId);
        return "goal/goalList";
    }

    // ---------------------------------------------------------------- 목표 생성

    @PostMapping("/create")
    public String create(@RequestParam Integer teamId,
                         @RequestParam GoalScope scope,
                         @ModelAttribute("form") GoalForm form,
                         BindingResult bindingResult,   // 반드시 GoalForm 바로 뒤에 둔다 (변환 오류를 400 대신 여기로 받는다)
                         @SessionAttribute(name = SESSION_USER, required = false) User user,
                         Model model, RedirectAttributes redirectAttributes) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        // POST 에서도 팀원 여부와 생성 권한을 다시 확인한다. 소유자는 항상 '로그인 사용자 본인'이다.
        teamManager.validateMember(teamId, userId);
        goalManager.validateCreatePermission(teamId, scope, userId);

        Map<String, String> errors;
        try {
            errors = goalManager.createGoal(teamId, scope, userId, form);
            // 마감일이 날짜로 변환되지 않으면 form.dueDate 는 null 이라 Manager 가 저장하지 않고 오류를 돌려준다.
            // 그 오류 문구를 "입력 안 함"이 아니라 "형식 오류"로 바꿔서 같은 화면에 보여준다.
            if (bindingResult.hasFieldErrors("dueDate")) {
                errors.put("dueDate", "마감일은 yyyy-MM-dd 형식의 날짜로 입력해 주세요.");
            }
        } catch (IllegalStateException e) {
            // 저장 오류: DAO 가 이미 롤백했다. 입력값(form)을 유지한 채 재시도를 안내한다.
            log.error("목표 저장 실패 teamId={}, scope={}, userId={}", teamId, scope, userId, e);
            fillListModel(model, teamId, scope, userId);
            model.addAttribute("message", "저장 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
            return "goal/goalList";
        }

        if (!errors.isEmpty()) {
            // 입력 오류: 저장 DAO 는 호출되지 않았다. 입력값(form)은 그대로 남아 있다.
            fillListModel(model, teamId, scope, userId);
            model.addAttribute("errors", errors);
            return "goal/goalList";
        }

        redirectAttributes.addAttribute("teamId", teamId);
        redirectAttributes.addAttribute("scope", scope.name());
        redirectAttributes.addFlashAttribute("savedMessage", "목표가 등록되었습니다.");
        return "redirect:/goal/list";
    }

    // ---------------------------------------------------------------- 달성 여부 변경

    @PostMapping("/achievement")
    public String updateAchievement(@RequestParam Integer goalId,
                                    @RequestParam boolean achieved,
                                    @RequestParam(required = false) String returnTo,
                                    @SessionAttribute(name = SESSION_USER, required = false) User user,
                                    RedirectAttributes redirectAttributes) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        // teamId·scope·소유자는 요청값이 아니라 DB 의 목표에서 가져온다 (요청 조작 방지).
        Goal goal = goalManager.getGoal(goalId);
        Integer teamId = goal.getTeam().getTeamId();
        teamManager.validateMember(teamId, userId);
        goalManager.validateManagePermission(goal, userId);

        goalManager.updateAchievement(goalId, achieved);

        redirectAttributes.addFlashAttribute("savedMessage",
                achieved ? "목표를 달성으로 표시했습니다." : "목표를 진행 중으로 되돌렸습니다.");

        // 홈의 체크리스트에서 눌렀으면 홈으로 돌아간다 (정해 둔 값만 허용)
        if ("main".equals(returnTo)) {
            return "redirect:/main";
        }

        redirectAttributes.addAttribute("teamId", teamId);
        redirectAttributes.addAttribute("scope", goal.getScope().name());
        return "redirect:/goal/list";
    }

    // ---------------------------------------------------------------- 내부

    /** 목록 화면에 필요한 모델 값 (list 와 입력/저장 오류 재표시가 함께 사용). */
    private void fillListModel(Model model, Integer teamId, GoalScope scope, Integer userId) {
        model.addAttribute("teamId", teamId);
        model.addAttribute("scope", scope);
        model.addAttribute("goals", goalManager.getGoals(teamId, scope, userId));
        model.addAttribute("canCreate", goalManager.canCreateGoal(teamId, scope, userId));
    }

    // ---------------------------------------------------------------- 예외 처리

    @ExceptionHandler({NotTeamMemberException.class, SecurityException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleForbidden(RuntimeException e, Model model) {
        model.addAttribute("message", e.getMessage());
        model.addAttribute("backUri", "/main");
        return "error/message";
    }

    /** 존재하지 않는 목표 */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(IllegalArgumentException e, Model model) {
        model.addAttribute("message", e.getMessage());
        model.addAttribute("backUri", "/main");
        return "error/message";
    }

    /** 조회·달성 변경 중 DB 오류 (생성 저장 오류는 create() 안에서 처리). SQL 상세는 노출하지 않는다. */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleDbFailure(IllegalStateException e, Model model) {
        log.error("목표 처리 중 DB 오류", e);
        model.addAttribute("message", "처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        model.addAttribute("backUri", "/main");
        return "error/message";
    }
}