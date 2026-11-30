package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.GoalScope;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyCategory;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamBookmark;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.GoalManager;
import com.DBP.StudyFit.manager.JoinApplicationManager;
import com.DBP.StudyFit.manager.TeamBookmarkManager;
import com.DBP.StudyFit.manager.TeamManager;
import com.DBP.StudyFit.manager.TeamScheduleManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import static com.DBP.StudyFit.controller.UserController.SESSION_USER;

@Controller
public class TeamController {

    private final TeamManager teamManager;
    private final TeamScheduleManager teamScheduleManager;
    private final GoalManager goalManager;
    private final JoinApplicationManager joinApplicationManager;
    private final TeamBookmarkManager teamBookmarkManager;
    private static final String LIST_VIEW = "team/list";

    public TeamController(TeamManager teamManager, TeamScheduleManager teamScheduleManager,
                          GoalManager goalManager, JoinApplicationManager joinApplicationManager,
                          TeamBookmarkManager teamBookmarkManager) {
        this.teamManager = teamManager;
        this.teamScheduleManager = teamScheduleManager;
        this.goalManager = goalManager;
        this.joinApplicationManager = joinApplicationManager;
        this.teamBookmarkManager = teamBookmarkManager;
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

    // 팀 상세 (비팀원) / 팀 홈 (팀원) - 같은 주소, 같은 view(team/detail.jsp)에서 isMember로 나눔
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

            Integer userId = user == null ? null : user.getUserId();
            boolean isMember = teamManager.isMember(members, userId);
            model.addAttribute("isMember", isMember);
            model.addAttribute("bookmarkedTeamIds", bookmarkedTeamIds(user));

            // 팀원이면 팀 홈(캘린더·체크리스트·가입 승인)에 쓸 정보를 더 넣는다
            if (isMember) {
                boolean isLeader = teamManager.isLeader(members, userId);
                model.addAttribute("isLeader", isLeader);
                model.addAttribute("schedules", teamScheduleManager.getSchedules(teamId, userId));
                model.addAttribute("goals", goalManager.getGoals(teamId, GoalScope.TEAM, userId));
                if (isLeader) {
                    model.addAttribute("applications",
                            joinApplicationManager.getPendingApplications(teamId, userId));
                }
            }
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/teams";
        }
        return DETAIL_VIEW;
    }

    // 팀 목록·검색
    @GetMapping("/teams")
    public String listTeams(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String region,
                            @RequestParam(defaultValue = "false") boolean recruitingOnly,
                            @SessionAttribute(name = SESSION_USER, required = false) User user,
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

        model.addAttribute("bookmarkedTeamIds", bookmarkedTeamIds(user));

        // 사용자가 입력한 값을 다시 넘겨서 폼에 그대로 남아 있게 함
        model.addAttribute("keyword", kw == null ? "" : kw);
        model.addAttribute("category", cat == null ? "" : cat.name());
        model.addAttribute("region", reg == null ? "" : reg.name());
        model.addAttribute("recruitingOnly", recruitingOnly);
        model.addAttribute("categories", StudyCategory.values());
        model.addAttribute("regions", RegionCode.values());
        return LIST_VIEW;
    }

    // 내가 찜한 팀의 teamId -> true 맵 (JSP에서 찜한 팀 표시용. 로그인 전이거나 조회 실패면 빈 맵)
    private Map<Integer, Boolean> bookmarkedTeamIds(User user) {
        Map<Integer, Boolean> ids = new HashMap<>();
        if (user == null) {
            return ids;
        }
        try {
            for (TeamBookmark bookmark : teamBookmarkManager.getMyBookmarks(user.getUserId())) {
                ids.put(bookmark.getTeamId(), Boolean.TRUE);
            }
        } catch (RuntimeException e) {
            return new HashMap<>();
        }
        return ids;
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