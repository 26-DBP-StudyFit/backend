package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.TeamManager;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;

@RestController
public class TeamController {

    private final TeamManager teamManager;

    public TeamController(TeamManager teamManager) {
        this.teamManager = teamManager;
    }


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
}