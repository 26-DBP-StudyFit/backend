package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.JoinApplication;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.ApplicationDetailDTO;
import com.DBP.StudyFit.exception.NotTeamLeaderException;
import com.DBP.StudyFit.manager.CandidateMatchManager;
import com.DBP.StudyFit.manager.JoinApplicationManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class JoinApplicationController {

    private final JoinApplicationManager joinApplicationManager;
    private final CandidateMatchManager candidateMatchManager;

    private static final String SESSION_USER = "loginUser";

    public JoinApplicationController(JoinApplicationManager joinApplicationManager,
                                     CandidateMatchManager candidateMatchManager) {
        this.joinApplicationManager = joinApplicationManager;
        this.candidateMatchManager = candidateMatchManager;
    }


    // 팀 가입 신청
    @PostMapping("/teams/{teamId}/applications")
    public String createApplication(@PathVariable int teamId,
                                                    @SessionAttribute(name = SESSION_USER, required = false) User user,
                                    RedirectAttributes ra) {
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            joinApplicationManager.createApplication(teamId, user.getUserId());
            ra.addFlashAttribute("message", "가입 신청이 완료되었습니다.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "처리 중 오류가 발생했습니다.");
        }

        return "redirect:/teams/" + teamId;
    }


    // 팀 가입 승인
    @PostMapping("/teams/{teamId}/applications/{applicationId}/approve")
    public String approveApplication(@PathVariable int teamId, @PathVariable int applicationId,
                                     @SessionAttribute(name = SESSION_USER, required = false) User user,
                                     RedirectAttributes ra) {

        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            joinApplicationManager.approveApplication(teamId, applicationId, user.getUserId());
            ra.addFlashAttribute("message", "가입 요청을 승인했습니다.");
            return "redirect:/teams/" + teamId; // 성공하면 팀 홈으로 돌아감
        } catch (NotTeamLeaderException e) {
            ra.addFlashAttribute("errorMessage", "팀장만 승인할 수 있습니다.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "처리 중 오류가 발생했습니다.");
        }

        return "redirect:/teams/" + teamId + "/applications/" + applicationId;
    }
    // 받은 가입 신청 목록 조회
    @GetMapping("/teams/{teamId}/applications")
    public String listApplications(@PathVariable int teamId,
                                   @SessionAttribute(name = SESSION_USER, required = false) User user,
                                   Model model, RedirectAttributes ra) {
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            model.addAttribute("applications",
                    joinApplicationManager.getPendingApplications(teamId, user.getUserId()));
            model.addAttribute("teamId", teamId);
        } catch (NotTeamLeaderException | IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/teams/" + teamId;
        }

        return "team/applicationList";
    }

    // 팀 가입 거절
    @PostMapping("/teams/{teamId}/applications/{applicationId}/reject")
    public String rejectApplication(@PathVariable int teamId, @PathVariable int applicationId,
                                    @SessionAttribute(name = SESSION_USER, required = false) User user,
                                    RedirectAttributes ra) {

        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            joinApplicationManager.rejectApplication(teamId, applicationId, user.getUserId());
            ra.addFlashAttribute("message", "가입 요청을 거절했습니다.");
            return "redirect:/teams/" + teamId; // 성공하면 팀 홈으로 돌아감
        } catch (NotTeamLeaderException e) {
            ra.addFlashAttribute("errorMessage", "팀장만 거절할 수 있습니다.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "처리 중 오류가 발생했습니다.");
        }

        return "redirect:/teams/" + teamId + "/applications/" + applicationId;
    }

    // 신청 상세 조회 (팀장이 신청을 확인할 때)
    @GetMapping("/teams/{teamId}/applications/{applicationId}")
    public String showApplicationDetail(
            @PathVariable("teamId") int teamId,
            @PathVariable("applicationId") int applicationId,
            @SessionAttribute(name = SESSION_USER, required = false) User user,
            Model model) {
        if (user == null) {
            return "redirect:/user/login";
        }

        JoinApplication application;
        try {
            application = joinApplicationManager.getApplicationDetail(teamId, applicationId, user.getUserId());
        } catch (NotTeamLeaderException | IllegalStateException e) {
            return "redirect:/teams/" + teamId;
        }

        model.addAttribute("application", candidateMatchManager.describeApplication(application));
        return "team/applicationDetail";
    }

    // 내 가입 신청 결과 조회 (신청자)
    @GetMapping("/my/applications")
    public String listMyApplications(@SessionAttribute(name = SESSION_USER, required = false) User user,
                                     Model model) {
        if (user == null) return "redirect:/user/login";

        try {
            List<ApplicationDetailDTO> applications =
                    joinApplicationManager.getSentApplications(user.getUserId());
            model.addAttribute("applications", applications);

            if (applications.isEmpty())
                model.addAttribute("message", "신청 내역이 없습니다.");
        } catch (IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }
        return "my/applicationList";
    }
}
