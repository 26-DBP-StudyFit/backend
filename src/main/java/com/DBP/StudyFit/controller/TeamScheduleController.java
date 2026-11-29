package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.*;
import com.DBP.StudyFit.exception.ScheduleChangeNotAllowedException;
import com.DBP.StudyFit.manager.TeamScheduleManager;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/schedule")
public class TeamScheduleController {

    // 로그인 시 세션에 저장하는 User 객체의 이름 / 로그인 화면 주소
    private static final String SESSION_USER = "loginUser";
    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private final TeamScheduleManager teamScheduleManager;

    public TeamScheduleController(TeamScheduleManager teamScheduleManager) {
        this.teamScheduleManager = teamScheduleManager;
    }

   // GET  /schedule/list?teamId=   팀 일정 목록 (팀원)
    @GetMapping("/list")
    public String list(@RequestParam int teamId, HttpSession session, Model model) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        model.addAttribute("teamId", teamId);
        try {
            model.addAttribute("schedules", teamScheduleManager.getSchedules(teamId, user.getUserId()));
            model.addAttribute("leader", teamScheduleManager.isLeader(teamId, user.getUserId()));
        } catch (SecurityException e) {
            model.addAttribute("schedules", List.of());
            model.addAttribute("leader", false);
            model.addAttribute("error", e.getMessage());
        }
        return "schedule/list";
    }

    // GET  /schedule/create?teamId= 일정 등록 화면 (팀장)
    @GetMapping("/create")
    public String createForm(@RequestParam int teamId, HttpSession session,
                             Model model, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        if (!teamScheduleManager.isLeader(teamId, user.getUserId())) {
            redirectAttributes.addFlashAttribute("error", "팀장만 일정을 등록할 수 있습니다.");
            return "redirect:/schedule/list?teamId=" + teamId;
        }

        model.addAttribute("teamId", teamId);
        model.addAttribute("schedule", new TeamSchedule());
        model.addAttribute("scheduleTypes", ScheduleType.values());
        return "schedule/form";
    }

    // POST /schedule/create         일정 등록 후 목록으로 redirect (팀장)
    @PostMapping("/create")
    public String create(@RequestParam int teamId,
                         @RequestParam(required = false) String title,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endAt,
                         @RequestParam(required = false) String location,
                         @RequestParam(required = false) ScheduleType scheduleType,
                         @RequestParam(required = false) String recurrenceRule,
                         HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        Team team = new Team();
        team.setTeamId(teamId);
        TeamSchedule schedule = new TeamSchedule(team, title, startAt, endAt, location, scheduleType, recurrenceRule);

        try {
            teamScheduleManager.createSchedule(schedule, user.getUserId());
        } catch (IllegalArgumentException e) {
            // 입력 오류: 입력값을 유지한 채 폼으로 돌아간다.
            model.addAttribute("error", e.getMessage());
            model.addAttribute("teamId", teamId);
            model.addAttribute("schedule", schedule);
            model.addAttribute("scheduleTypes", ScheduleType.values());
            return "schedule/form";
        } catch (SecurityException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/schedule/list?teamId=" + teamId;
        }

        return "redirect:/schedule/list?teamId=" + teamId;
    }

    // ---------------------------------------------------------------- 일정 수정·삭제 (FR-D-03, FR-D-08)

    // GET  /schedule/edit?scheduleId=  일정 수정 화면 (팀장, 예정인 일정만)
    @GetMapping("/edit")
    public String editForm(@RequestParam Integer scheduleId, HttpSession session, Model model,
                           RedirectAttributes redirectAttributes, HttpServletResponse response) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        TeamSchedule schedule;
        try {
            schedule = teamScheduleManager.getSchedule(scheduleId);
        } catch (IllegalArgumentException e) {
            return errorPage(response, model, HttpServletResponse.SC_NOT_FOUND, e.getMessage(), "/main");
        } catch (IllegalStateException e) {
            return errorPage(response, model, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage(), "/main");
        }

        int teamId = schedule.getTeam().getTeamId();
        if (!teamScheduleManager.isLeader(teamId, user.getUserId())) {
            redirectAttributes.addFlashAttribute("error", "팀장만 일정을 수정할 수 있습니다.");
            return "redirect:/schedule/list?teamId=" + teamId;
        }
        try {
            teamScheduleManager.validateScheduleChange(schedule);
        } catch (ScheduleChangeNotAllowedException e) {
            return errorPage(response, model, HttpServletResponse.SC_CONFLICT, e.getMessage(),
                    "/schedule/list?teamId=" + teamId);
        }

        fillEditForm(model, teamId, schedule);
        return "schedule/form";
    }

    // POST /schedule/update         일정 수정 후 목록으로 redirect (팀장, 예정인 일정만)
    @PostMapping("/update")
    public String update(@RequestParam Integer scheduleId,
                         @RequestParam(required = false) String title,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endAt,
                         @RequestParam(required = false) String location,
                         @RequestParam(required = false) ScheduleType scheduleType,
                         @RequestParam(required = false) String recurrenceRule,
                         HttpSession session, Model model, RedirectAttributes redirectAttributes,
                         HttpServletResponse response) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        // 요청에는 일정 ID만 오므로 팀 ID는 기존 일정에서 가져온다.
        int teamId;
        try {
            teamId = teamScheduleManager.getSchedule(scheduleId).getTeam().getTeamId();
        } catch (IllegalArgumentException e) {
            return errorPage(response, model, HttpServletResponse.SC_NOT_FOUND, e.getMessage(), "/main");
        } catch (IllegalStateException e) {
            return errorPage(response, model, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage(), "/main");
        }

        Team team = new Team();
        team.setTeamId(teamId);
        TeamSchedule changes = new TeamSchedule(team, title, startAt, endAt, location, scheduleType, recurrenceRule);
        changes.setTeamScheduleId(scheduleId);

        try {
            teamScheduleManager.updateSchedule(changes, user.getUserId());
        } catch (IllegalArgumentException e) {
            // 입력 오류(또는 그 사이 삭제된 일정): 입력값을 유지한 채 수정 화면으로 돌아간다.
            model.addAttribute("error", e.getMessage());
            fillEditForm(model, teamId, changes);
            return "schedule/form";
        } catch (SecurityException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/schedule/list?teamId=" + teamId;
        } catch (ScheduleChangeNotAllowedException e) {
            return errorPage(response, model, HttpServletResponse.SC_CONFLICT, e.getMessage(),
                    "/schedule/list?teamId=" + teamId);
        } catch (IllegalStateException e) {
            // 저장 실패(DB 오류): 입력값을 유지한 채 수정 화면으로 돌아간다.
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            model.addAttribute("error", e.getMessage());
            fillEditForm(model, teamId, changes);
            return "schedule/form";
        }

        redirectAttributes.addFlashAttribute("savedMessage", "일정을 수정했습니다.");
        return "redirect:/schedule/list?teamId=" + teamId;
    }

    // POST /schedule/delete         일정 삭제 후 목록으로 redirect (팀장, 예정인 일정만)
    @PostMapping("/delete")
    public String delete(@RequestParam Integer scheduleId, HttpSession session, Model model,
                         RedirectAttributes redirectAttributes, HttpServletResponse response) {
        User user = (User) session.getAttribute(SESSION_USER);
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        int teamId;
        try {
            teamId = teamScheduleManager.getSchedule(scheduleId).getTeam().getTeamId();
        } catch (IllegalArgumentException e) {
            return errorPage(response, model, HttpServletResponse.SC_NOT_FOUND, e.getMessage(), "/main");
        } catch (IllegalStateException e) {
            return errorPage(response, model, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage(), "/main");
        }

        try {
            teamScheduleManager.deleteSchedule(scheduleId, user.getUserId());
        } catch (IllegalArgumentException e) {
            return errorPage(response, model, HttpServletResponse.SC_NOT_FOUND, e.getMessage(),
                    "/schedule/list?teamId=" + teamId);
        } catch (SecurityException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/schedule/list?teamId=" + teamId;
        } catch (ScheduleChangeNotAllowedException e) {
            return errorPage(response, model, HttpServletResponse.SC_CONFLICT, e.getMessage(),
                    "/schedule/list?teamId=" + teamId);
        } catch (IllegalStateException e) {
            return errorPage(response, model, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage(),
                    "/schedule/list?teamId=" + teamId);
        }

        redirectAttributes.addFlashAttribute("savedMessage", "일정을 삭제했습니다.");
        return "redirect:/schedule/list?teamId=" + teamId;
    }

    // 수정 화면(schedule/form)에 필요한 값을 채운다. mode 로 등록/수정을 구분한다.
    private void fillEditForm(Model model, int teamId, TeamSchedule schedule) {
        model.addAttribute("mode", "EDIT");
        model.addAttribute("teamId", teamId);
        model.addAttribute("schedule", schedule);
        model.addAttribute("scheduleTypes", ScheduleType.values());
    }

    // 오류 화면(error/message): 상태 코드를 지정하고 메시지와 돌아갈 주소를 넘긴다.
    private String errorPage(HttpServletResponse response, Model model, int status, String message, String backUri) {
        response.setStatus(status);
        model.addAttribute("message", message);
        model.addAttribute("backUri", backUri);
        return "error/message";
    }
}