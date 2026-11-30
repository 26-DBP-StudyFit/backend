package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.dao.JoinApplicationDAO;
import com.DBP.StudyFit.dao.TeamDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.JoinApplication;
import com.DBP.StudyFit.domain.JoinApplicationStatus;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamMemberRole;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.ActivityManager;
import com.DBP.StudyFit.manager.CandidateMatchManager;
import com.DBP.StudyFit.manager.JoinApplicationManager;
import com.DBP.StudyFit.manager.MatchingManager;
import com.DBP.StudyFit.manager.StudyProfileManager;
import com.DBP.StudyFit.manager.TeamManager;
import com.DBP.StudyFit.manager.UserManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class CandidateMatchControllerTest {
    private static final int TEAM_ID = 20;
    private static final int OTHER_TEAM_ID = 30;
    private static final int LEADER_ID = 1;
    private static final int CANDIDATE_ID = 2;
    private static final int APPLICATION_ID = 40;
    private static final String DETAIL = "/teams/{teamId}/applications/{applicationId}";
    private static final String MATCH = "/leader/teams/{teamId}/candidates/{candidateId}/match";

    private final JoinApplicationDAO applications = mock(JoinApplicationDAO.class);
    private final TeamMemberDAO members = mock(TeamMemberDAO.class);
    private final TeamManager teams = mock(TeamManager.class);
    private final UserManager users = mock(UserManager.class);
    private final StudyProfileManager profiles = mock(StudyProfileManager.class);
    private final ActivityManager activities = mock(ActivityManager.class);
    private final User leader = new User();
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        JoinApplicationManager joins = new JoinApplicationManager(applications, members, mock(TeamDAO.class));
        CandidateMatchManager matches = new CandidateMatchManager(
                joins, teams, users, profiles, new MatchingManager(profiles, teams), activities);
        mvc = MockMvcBuilders.standaloneSetup(
                new JoinApplicationController(joins, matches), new CandidateMatchController(matches)).build();

        leader.setUserId(LEADER_ID);
        when(members.isLeader(TEAM_ID, LEADER_ID)).thenReturn(true);

        Team team = new Team();
        team.setTeamId(TEAM_ID);
        when(teams.findTeam(TEAM_ID)).thenReturn(team);
        when(teams.findMembers(TEAM_ID))
                .thenReturn(List.of(new TeamMember(TEAM_ID, LEADER_ID, TeamMemberRole.LEADER, null)));

        User candidate = new User();
        candidate.setUserId(CANDIDATE_ID);
        candidate.setName("신청자");
        when(users.findUser(CANDIDATE_ID)).thenReturn(candidate);
    }

    @Test
    void bothPagesDisplayTheSameRoundedScore() throws Exception {
        givenApplication(JoinApplicationStatus.PENDING);
        when(profiles.findProfile(CANDIDATE_ID)).thenReturn(
                new StudyProfile(CANDIDATE_ID, "M", null, null, "M", null, null));
        when(profiles.findProfile(LEADER_ID)).thenReturn(
                new StudyProfile(LEADER_ID, "M", null, null, "H", null, null));

        expectDisplayedScore(79);

        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(model().attribute("criterionReasons",
                        hasEntry("STUDY_TIME", "팀원의 유효 응답 1건과 비교한 점수의 평균입니다.")));
    }

    @Test
    void zeroScoreAndMissingScoreAreDistinctOnBothPages() throws Exception {
        givenApplication(JoinApplicationStatus.PENDING);
        when(profiles.findProfile(CANDIDATE_ID)).thenReturn(
                new StudyProfile(CANDIDATE_ID, "M", null, null, null, null, null));
        when(profiles.findProfile(LEADER_ID)).thenReturn(
                new StudyProfile(LEADER_ID, "N", null, null, null, null, null));
        expectDisplayedScore(0);

        when(profiles.findProfile(CANDIDATE_ID)).thenReturn(null);
        expectDisplayedScore(null);
    }

    @Test
    void bothPagesApplyTheSameAvailableActivityScore() throws Exception {
        givenApplication(JoinApplicationStatus.PENDING);
        when(profiles.findProfile(CANDIDATE_ID)).thenReturn(
                new StudyProfile(CANDIDATE_ID, "M", null, null, null, null, null));
        when(profiles.findProfile(LEADER_ID)).thenReturn(
                new StudyProfile(LEADER_ID, "M", null, null, null, null, null));

        when(activities.calculateOverallActivityMetrics(CANDIDATE_ID))
                .thenReturn(ActivityMetrics.calculate(List.of(AttendanceStatus.ABSENT), 1, 0));
        expectDisplayedScore(67);

        when(activities.calculateOverallActivityMetrics(CANDIDATE_ID))
                .thenReturn(ActivityMetrics.calculate(List.of(AttendanceStatus.ABSENT), 0, 0));
        expectDisplayedScore(100);
    }

    @Test
    void candidateActivityModelDistinguishesZeroFromMissing() throws Exception {
        givenApplication(JoinApplicationStatus.PENDING);
        when(activities.calculateOverallActivityMetrics(CANDIDATE_ID))
                .thenReturn(ActivityMetrics.calculate(List.of(AttendanceStatus.ABSENT), 1, 0),
                        ActivityMetrics.calculate(List.of(AttendanceStatus.PRESENT), 0, 0),
                        ActivityMetrics.calculate(List.of(), 0, 0));

        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isOk())
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("attendanceRate", is(0.0))))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("goalAchievementRate", is(0.0))))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("activityScore", is(0.0))));
        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("attendanceRate", is(1.0))))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("activityScore", nullValue())));
        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("attendanceRate", nullValue())))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("goalAchievementRate", nullValue())))
                .andExpect(model().attribute("candidateActivityMetrics", hasProperty("activityScore", nullValue())));
    }

    @Test
    void anonymousRequestRedirectsToLogin() throws Exception {
        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/login"));
        verifyNoInteractions(applications, teams, activities);
    }

    @Test
    void nonLeaderCannotLookUpApplicationsOrScores() throws Exception {
        User member = new User();
        member.setUserId(5);

        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, member))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/message"))
                .andExpect(model().attributeDoesNotExist("candidateName", "criterionScores"));
        verifyNoInteractions(applications, teams, activities);
    }

    @Test
    void teamLeaderCannotAccessCandidateOfAnotherTeam() throws Exception {
        givenApplication(JoinApplicationStatus.PENDING);
        when(members.isLeader(OTHER_TEAM_ID, LEADER_ID)).thenReturn(true);

        mvc.perform(get(MATCH, OTHER_TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isNotFound())
                .andExpect(model().attributeDoesNotExist("candidateName", "criterionScores"));
        mvc.perform(get(DETAIL, OTHER_TEAM_ID, APPLICATION_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(redirectedUrl("/teams/" + OTHER_TEAM_ID));

        verify(applications).findPendingCandidateApplication(OTHER_TEAM_ID, CANDIDATE_ID);
        verifyNoInteractions(teams, activities);
    }

    @Test
    void processedApplicationIsStillVisibleWithoutCandidateEvaluation() throws Exception {
        givenApplication(JoinApplicationStatus.APPROVED);

        mvc.perform(get(DETAIL, TEAM_ID, APPLICATION_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isOk())
                .andExpect(model().attribute("application", hasProperty("matchAvailable", is(false))));
        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isNotFound());
        verifyNoInteractions(activities);
    }

    private void givenApplication(JoinApplicationStatus status) {
        JoinApplication application = new JoinApplication(
                APPLICATION_ID, status, LocalDateTime.of(2026, 11, 29, 10, 0), null, TEAM_ID, CANDIDATE_ID);
        when(applications.findApplicationById(APPLICATION_ID)).thenReturn(application);
        when(applications.findPendingCandidateApplication(TEAM_ID, CANDIDATE_ID))
                .thenReturn(status == JoinApplicationStatus.PENDING
                        ? Optional.of(application) : Optional.empty());
    }

    private void expectDisplayedScore(Integer score) throws Exception {
        mvc.perform(get(DETAIL, TEAM_ID, APPLICATION_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isOk())
                .andExpect(view().name("team/applicationDetail"))
                .andExpect(model().attribute("application", hasProperty("matchPercent", is(score))));

        mvc.perform(get(MATCH, TEAM_ID, CANDIDATE_ID).sessionAttr(UserController.SESSION_USER, leader))
                .andExpect(status().isOk())
                .andExpect(view().name("team/candidateMatch"))
                .andExpect(model().attribute("applicationId", APPLICATION_ID))
                .andExpect(model().attribute("matchPercent", score == null ? nullValue() : is(score)));
    }
}
