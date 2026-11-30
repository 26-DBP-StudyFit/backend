package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyCategory;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.TeamManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;


import static com.DBP.StudyFit.controller.UserController.SESSION_USER;

@Controller
public class TeamController {

    private final TeamManager teamManager;
    private static final String LIST_VIEW = "team/list";

    public TeamController(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    private static final String LOGIN_REDIRECT = "redirect:/user/login";
    private static final String CREATE_VIEW = "team/createForm";
    private static final String DETAIL_VIEW = "team/detail";

    //팀 생성
    @PostMapping("/teams")
    public String createTeam(@ModelAttribute Team team,
                             @SessionAttribute(name = SESSION_USER, required = false) User user,
                             RedirectAttributes ra) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        try {
            int teamId = teamManager.createTeam(team, user.getUserId());
            ra.addFlashAttribute("message", "팀을 만들었어요.");
            return "redirect:/teams/" + teamId;
        } catch (SQLException | RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "팀 생성 중 오류가 발생했습니다.");
            return "redirect:/teams/new";
        }
    }

    @GetMapping("/teams/new")
    public String showCreateForm(@SessionAttribute(name = SESSION_USER, required = false) User user) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        return CREATE_VIEW;
    }

    // 팀 상세 (가입 전·비팀원)
    @GetMapping("/teams/{teamId}")
    public String showTeamDetail(@PathVariable int teamId,
                                 @SessionAttribute(name = SESSION_USER, required = false) User user,
                                 Model model, RedirectAttributes ra) {
        try {
            Team team = teamManager.getTeam(teamId);
            List<TeamMember> members = teamManager.findMembers(teamId);

            model.addAttribute("team", team);
            model.addAttribute("members", members);                 // 팀장 먼저 정렬됨, m.user.name 에 이름
            model.addAttribute("memberCount", members.size());
            model.addAttribute("full", members.size() >= team.getRecruitCount());
            model.addAttribute("isMember",
                    teamManager.isMember(members, user == null ? null : user.getUserId()));
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/teams";
        }
        // isMember이면 팀 홈으로
        return DETAIL_VIEW;
    }

    // 팀 목록·검색
    @GetMapping("/teams")
    public String listTeams(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String region,
                            @RequestParam(defaultValue = "false") boolean recruitingOnly,
                            Model model) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        StudyCategory cat = parseEnum(StudyCategory.class, category);
        RegionCode reg = parseEnum(RegionCode.class, region);

        try {
            List<Team> teams = teamManager.searchTeams(kw, cat, reg, recruitingOnly);
            model.addAttribute("teams", teams);
            model.addAttribute("memberCounts", teamManager.countMembers(teams));
        } catch (IllegalStateException e) {
            model.addAttribute("teams", List.of());
            model.addAttribute("memberCounts", Map.of());
            model.addAttribute("errorMessage", e.getMessage());
        }

        // 사용자가 입력한 값을 다시 넘겨서 폼에 그대로 남아 있게 함
        model.addAttribute("keyword", kw == null ? "" : kw);
        model.addAttribute("category", cat == null ? "" : cat.name());
        model.addAttribute("region", reg == null ? "" : reg.name());
        model.addAttribute("recruitingOnly", recruitingOnly);
        model.addAttribute("categories", StudyCategory.values());
        model.addAttribute("regions", RegionCode.values());
        return LIST_VIEW;
    }

    // URL로 들어온 문자열을 ENUM으로 변환해 줌
    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}