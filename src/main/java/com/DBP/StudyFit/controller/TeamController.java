package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.TeamManager;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;


import static com.DBP.StudyFit.controller.UserController.SESSION_USER;

@Controller
public class TeamController {

    private final TeamManager teamManager;

    public TeamController(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private static final String CREATE_VIEW = "team/createForm";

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
}