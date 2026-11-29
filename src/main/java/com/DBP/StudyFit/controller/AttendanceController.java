package com.DBP.StudyFit.controller;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamSchedule;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.AttendanceForm;
import com.DBP.StudyFit.exception.NotTeamMemberException;
import com.DBP.StudyFit.manager.AttendanceManager;
import com.DBP.StudyFit.manager.TeamManager;
import com.DBP.StudyFit.manager.TeamScheduleManager;

/**
 * UC-D-09 모임별 출석 기록 화면 조회·저장 (FR-D-05).
 *
 *  GET  /attendance/edit?scheduleId=   출석 기록 화면 (기존 값 표시, 기록 없는 팀원은 미기록)
 *  POST /attendance/save               출석 저장 → 성공 시 /attendance/edit?scheduleId= 로 redirect
 *
 * 출석 기록은 팀장만 할 수 있다.
 * 처리 순서: 일정 조회(teamId 확보) → 팀장 확인(TeamManager.validateLeader) → 실행.
 * 요청에는 팀 ID가 없으므로 팀은 항상 DB 의 일정에서 가져온다 (요청 조작 방지).
 *
 * [Spring 사용 부분] @Controller, @RequestMapping, @GetMapping, @PostMapping, @ModelAttribute,
 *                    @RequestParam, @SessionAttribute, @ExceptionHandler (기본 MVC 기능만 사용)
 */
@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    /** 로그인 처리(UC-A-03)가 세션에 User 를 저장하는 키 */
    private static final String SESSION_USER = "loginUser";
    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private static final Logger log = LoggerFactory.getLogger(AttendanceController.class);

    private final TeamManager teamManager;
    private final TeamScheduleManager teamScheduleManager;
    private final AttendanceManager attendanceManager;

    public AttendanceController(TeamManager teamManager, TeamScheduleManager teamScheduleManager,
                                AttendanceManager attendanceManager) {
        this.teamManager = teamManager;
        this.teamScheduleManager = teamScheduleManager;
        this.attendanceManager = attendanceManager;
    }

    // ---------------------------------------------------------------- 출석 기록 화면 조회

    @GetMapping("/edit")
    public String edit(@RequestParam Integer scheduleId,
                       @SessionAttribute(name = SESSION_USER, required = false) User user,
                       Model model) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        TeamSchedule schedule = teamScheduleManager.getSchedule(scheduleId);
        teamManager.validateLeader(schedule.getTeam().getTeamId(), userId);

        List<TeamMember> members = attendanceManager.getMembers(schedule.getTeam().getTeamId());
        AttendanceForm form = attendanceManager.getAttendanceSheet(schedule, members);

        model.addAttribute("schedule", schedule);
        model.addAttribute("members", members);
        model.addAttribute("form", form);
        return "attendance/edit";
    }

    // ---------------------------------------------------------------- 출석 저장

    @PostMapping("/save")
    public String save(@RequestParam Integer scheduleId,
                       @ModelAttribute("form") AttendanceForm form,
                       @SessionAttribute(name = SESSION_USER, required = false) User user,
                       Modelgit model, RedirectAttributes redirectAttributes) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        Integer userId = user.getUserId();

        // POST 에서도 일정과 팀장 여부를 다시 확인한다. 기록자는 항상 '로그인 사용자 본인'이다.
        TeamSchedule schedule = teamScheduleManager.getSchedule(scheduleId);
        teamManager.validateLeader(schedule.getTeam().getTeamId(), userId);

        List<TeamMember> members = attendanceManager.getMembers(schedule.getTeam().getTeamId());
        form.setScheduleId(scheduleId);
        model.addAttribute("schedule", schedule);
        model.addAttribute("members", members);

        Map<String, String> errors;
        try {
            errors = attendanceManager.saveAttendance(schedule, userId, members, form);
        } catch (IllegalStateException e) {
            // 저장 오류: DAO 가 이미 전체를 롤백했다. 제출값(form)을 유지한 채 재시도를 안내한다.
            log.error("출석 저장 실패 scheduleId={}, userId={}", scheduleId, userId, e);
            model.addAttribute("message", "저장 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
            return "attendance/edit";
        }

        if (!errors.isEmpty()) {
            // 입력 오류: 저장 DAO 는 호출되지 않았다. 제출값(form)은 그대로 남아 있다.
            model.addAttribute("errors", errors);
            return "attendance/edit";
        }

        redirectAttributes.addAttribute("scheduleId", scheduleId);
        redirectAttributes.addFlashAttribute("savedMessage", "출석이 저장되었습니다.");
        return "redirect:/attendance/edit";
    }

    // ---------------------------------------------------------------- 예외 처리

    @ExceptionHandler({NotTeamMemberException.class, SecurityException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleForbidden(RuntimeException e, Model model) {
        model.addAttribute("message", e.getMessage());
        model.addAttribute("backUri", "/main");
        return "error/message";
    }

    /** 존재하지 않는 일정 */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(IllegalArgumentException e, Model model) {
        model.addAttribute("message", e.getMessage());
        model.addAttribute("backUri", "/main");
        return "error/message";
    }

    /** 조회 중 DB 오류 (저장 오류는 save() 안에서 처리). SQL 상세는 노출하지 않는다. */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleDbFailure(IllegalStateException e, Model model) {
        log.error("출석 처리 중 DB 오류", e);
        model.addAttribute("message", "처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        model.addAttribute("backUri", "/main");
        return "error/message";
    }
}