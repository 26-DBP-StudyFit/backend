package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.ReceivedApplicationDetailDto;
import com.DBP.StudyFit.exception.NotTeamLeaderException;
import com.DBP.StudyFit.manager.CandidateMatchManager;
import com.DBP.StudyFit.manager.CandidateMatchManager.MatchPage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class CandidateMatchController {
    private final CandidateMatchManager candidateMatchManager;

    public CandidateMatchController(CandidateMatchManager candidateMatchManager) {
        this.candidateMatchManager = candidateMatchManager;
    }

    @GetMapping("/leader/teams/{teamId}/candidates/{candidateId}/match")
    public ModelAndView showCandidateMatch(
            @PathVariable("teamId") int teamId,
            @PathVariable("candidateId") int candidateId,
            @SessionAttribute(name = UserController.SESSION_USER, required = false) User user) {
        if (user == null) {
            return new ModelAndView("redirect:/user/login");
        }

        try {
            return candidateMatchManager.evaluateCandidate(teamId, candidateId, user.getUserId())
                    .map(this::matchView)
                    .orElseGet(() -> errorView(
                            HttpStatus.NOT_FOUND, "평가할 수 있는 가입 신청이 없습니다."));
        } catch (NotTeamLeaderException e) {
            return errorView(HttpStatus.FORBIDDEN, "팀장만 후보 적합도를 확인할 수 있습니다.");
        }
    }

    private ModelAndView matchView(MatchPage page) {
        ReceivedApplicationDetailDto application = page.application();
        ModelAndView view = new ModelAndView("team/candidateMatch");
        view.addObject("applicationId", application.getApplicationId());
        view.addObject("candidateId", application.getApplicantId());
        view.addObject("candidateName", application.getApplicantName());
        view.addObject("studyProfile", application.getStudyProfile());
        view.addObject("team", page.team());
        view.addObject("matchPercent", application.getMatchPercent());
        view.addObject("criterionScores", page.matchResult().getCriterionScores());
        view.addObject("criterionReasons", page.criterionReasons());
        view.addObject("candidateActivityMetrics", page.activityMetrics());
        return view;
    }

    private ModelAndView errorView(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("error/message");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("message", message);
        return view;
    }
}
