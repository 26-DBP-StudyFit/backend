package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.TeamManager;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.util.List;

@RestController
public class TeamController {

    private final TeamManager teamManager;

    public TeamController(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    private static final String SESSION_USER = "loginUser";
    private static final String DETAIL_VIEW = "team/detail";

    //팀 생성
    @PostMapping("/teams")
    public String createTeam(@ModelAttribute Team team,
                             @SessionAttribute(name = UserController.SESSION_USER, required = false) User user) {
        if (user == null) {
            return "로그인이 필요합니다.";
        }

        try {
            teamManager.createTeam(team, user.getUserId());
            return "팀 생성 완료";
        } catch (SQLException | RuntimeException e) {
            e.printStackTrace();
            return "팀 생성 실패";
        }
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
}