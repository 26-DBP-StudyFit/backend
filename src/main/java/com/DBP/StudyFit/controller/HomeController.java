package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.Goal;
import com.DBP.StudyFit.domain.GoalScope;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamBookmark;
import com.DBP.StudyFit.domain.TeamSchedule;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.GoalManager;
import com.DBP.StudyFit.manager.TeamBookmarkManager;
import com.DBP.StudyFit.manager.TeamManager;
import com.DBP.StudyFit.manager.TeamScheduleManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.DBP.StudyFit.controller.UserController.SESSION_USER;

/**
 * 도입 화면 / 홈 화면.
 *
 *  GET /        로그인 전 → 도입 화면(intro), 로그인 후 → 홈 화면(main)
 *  GET /main    홈 화면 (로그인 필요). 오류 화면의 "홈으로" 링크가 가리키는 주소
 *
 * 홈 화면이 쓰는 모델 속성
 *  teams            참여 중인 스터디 목록 ("내가 가입한 팀만"을 끄면 전체 팀 검색 결과)
 *  memberCounts     teamId → 현재 팀원 수
 *  schedules        내가 가입한 모든 팀의 일정 (캘린더)
 *  goals            내가 가입한 모든 팀의 팀 목표 + 내 개인 목표 (체크리스트)
 *  bookmarkedTeams  내가 찜한 팀 (즐겨찾기)
 */
@Controller
public class HomeController {

    private static final String LOGIN_REDIRECT = "redirect:/user/login";
    private static final String INTRO_VIEW = "intro";
    private static final String MAIN_VIEW = "main";

    private final TeamManager teamManager;
    private final TeamScheduleManager teamScheduleManager;
    private final GoalManager goalManager;
    private final TeamBookmarkManager teamBookmarkManager;

    public HomeController(TeamManager teamManager, TeamScheduleManager teamScheduleManager,
                          GoalManager goalManager, TeamBookmarkManager teamBookmarkManager) {
        this.teamManager = teamManager;
        this.teamScheduleManager = teamScheduleManager;
        this.goalManager = goalManager;
        this.teamBookmarkManager = teamBookmarkManager;
    }

    // 도입 화면 (로그인한 사용자는 홈 화면)
    @GetMapping("/")
    public String index(@SessionAttribute(name = SESSION_USER, required = false) User user,
                        Model model) {
        if (user == null) {
            return INTRO_VIEW;
        }
        return showMain(user, null, true, model);
    }

    // 홈 화면
    // submitted: 검색 폼을 제출했는지 여부. 처음 들어올 때는 "내가 가입한 팀만"이 켜져 있음
    @GetMapping("/main")
    public String main(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String submitted,
                       @RequestParam(defaultValue = "false") boolean mine,
                       @SessionAttribute(name = SESSION_USER, required = false) User user,
                       Model model) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }
        return showMain(user, keyword, submitted == null || mine, model);
    }

    private String showMain(User user, String keyword, boolean mineOnly, Model model) {
        int userId = user.getUserId();
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        List<Team> teams = new ArrayList<>();
        List<Team> myTeams = new ArrayList<>();
        Map<Integer, Integer> memberCounts = Map.of();
        List<TeamSchedule> schedules = new ArrayList<>();
        List<Goal> goals = new ArrayList<>();
        List<Team> bookmarkedTeams = new ArrayList<>();

        try {
            // 캘린더·체크리스트는 검색 조건과 상관없이 내가 가입한 모든 팀 기준
            myTeams = teamManager.findMyTeams(userId);

            teams = mineOnly
                    ? filterByKeyword(myTeams, kw)
                    : teamManager.searchTeams(kw, null, null, false);
            memberCounts = teamManager.countMembers(teams);

            for (Team team : myTeams) {
                int teamId = team.getTeamId();
                schedules.addAll(teamScheduleManager.getSchedules(teamId, userId));
                goals.addAll(goalManager.getGoals(teamId, GoalScope.TEAM, userId));
                goals.addAll(goalManager.getGoals(teamId, GoalScope.PERSONAL, userId));
            }

            for (TeamBookmark bookmark : teamBookmarkManager.getMyBookmarks(userId)) {
                if (bookmark.getTeam() != null) {
                    bookmarkedTeams.add(bookmark.getTeam());
                }
            }
        } catch (IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }

        model.addAttribute("teams", teams);
        model.addAttribute("myTeams", myTeams);
        model.addAttribute("memberCounts", memberCounts);
        model.addAttribute("schedules", schedules);
        model.addAttribute("goals", goals);
        model.addAttribute("bookmarkedTeams", bookmarkedTeams);
        return MAIN_VIEW;
    }

    // 내 팀 중에서 제목·소개글에 검색어가 들어간 팀만 남김 (TeamDAO.searchTeams와 같은 기준)
    private List<Team> filterByKeyword(List<Team> teams, String keyword) {
        if (keyword == null) {
            return teams;
        }
        String lower = keyword.toLowerCase();
        return teams.stream()
                .filter(t -> contains(t.getTitle(), lower) || contains(t.getDescription(), lower))
                .toList();
    }

    private boolean contains(String text, String lowerKeyword) {
        return text != null && text.toLowerCase().contains(lowerKeyword);
    }
}
