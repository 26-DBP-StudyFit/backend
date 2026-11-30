package com.DBP.StudyFit.controller;

import java.sql.SQLException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.ModelAndView;

import com.DBP.StudyFit.domain.TeamBalanceResult;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.exception.NotTeamLeaderException;
import com.DBP.StudyFit.manager.TeamBalanceManager;
import com.DBP.StudyFit.manager.TeamBalanceManager.CandidateUnavailableException;

@Controller
@RequestMapping("/leader/teams/{teamId}/balance")
public class TeamBalanceController {
    private static final Logger LOG = LoggerFactory.getLogger(TeamBalanceController.class);

    private final TeamBalanceManager balanceManager;

    public TeamBalanceController(TeamBalanceManager balanceManager) {
        this.balanceManager = balanceManager;
    }

    @GetMapping("/form")
    public String showTeamBalanceForm(
            @PathVariable("teamId") int teamId,
            @RequestParam(name = "candidateId", required = false) Integer candidateId,
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user,
            Model model) throws SQLException {
        if (user == null) {
            return "redirect:/user/login";
        }

        TeamBalanceManager.FormData form = balanceManager.getTeamBalanceFormData(
                teamId, user.getUserId());
        model.addAttribute("team", form.team());
        model.addAttribute("members", form.members());
        model.addAttribute("candidates", form.candidates());
        model.addAttribute("memberTypes", form.memberTypes());

        if (candidateId != null && form.candidates().stream()
                .anyMatch(application -> application.getUserId() == candidateId)) {
            model.addAttribute("candidateId", candidateId);
        }
        return "team/teamBalanceForm";
    }

    @PostMapping
    public String analyzeTeamBalance(
            @PathVariable("teamId") int teamId,
            @RequestParam(name = "candidateId", required = false) Integer candidateId,
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user,
            Model model) throws SQLException {
        if (user == null) {
            return "redirect:/user/login";
        }

        TeamBalanceResult result = balanceManager.analyzeBalance(teamId, user.getUserId(), candidateId);
        model.addAttribute("balanceResult", result);
        model.addAttribute("balanceItems", result.getItems());
        return "team/teamBalanceResult";
    }

    @ExceptionHandler(NotTeamLeaderException.class)
    public ModelAndView forbidden(NotTeamLeaderException exception) {
        return error(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(CandidateUnavailableException.class)
    public ModelAndView unavailable(CandidateUnavailableException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({SQLException.class, IllegalStateException.class})
    public ModelAndView readFailed(Exception exception) {
        LOG.error("팀 구성 균형 분석 조회 실패", exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "팀 구성 정보를 가져오지 못했습니다.");
    }

    private ModelAndView error(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("error/message");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("message", message);
        return view;
    }
}
