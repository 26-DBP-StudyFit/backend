package com.DBP.StudyFit.controller;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamBalanceResult;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamMemberRole;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.ApplicationListDTO;
import com.DBP.StudyFit.exception.NotTeamMemberException;
import com.DBP.StudyFit.manager.ActivityManager;
import com.DBP.StudyFit.manager.JoinApplicationManager;
import com.DBP.StudyFit.manager.MatchingManager;
import com.DBP.StudyFit.manager.StudyProfileManager;
import com.DBP.StudyFit.manager.TeamBalanceManager;
import com.DBP.StudyFit.manager.TeamManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class TeamBalanceControllerTest {
    private static final String URL = "/leader/teams/20/balance";
    private static final int TEAM_ID = 20;
    private static final int LEADER_ID = 1;
    private static final int CANDIDATE_ID = 5;
    private static final int APPLICATION_ID = 40;
    private static final String USER = UserController.SESSION_USER;

    private final TeamManager teams = mock(TeamManager.class);
    private final JoinApplicationManager applications = mock(JoinApplicationManager.class);
    private final StudyProfileManager profiles = mock(StudyProfileManager.class);
    private final ActivityManager activity = mock(ActivityManager.class);
    private final Connection connection = mock(Connection.class);
    private final User leader = new User();
    private final ApplicationListDTO candidate = new ApplicationListDTO();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TeamBalanceController(
            new TeamBalanceManager(teams, applications, profiles, new MatchingManager(profiles, teams), activity))).build();

    @BeforeEach
    void setUp() {
        leader.setUserId(LEADER_ID);
        Team team = new Team();
        team.setTeamId(TEAM_ID);
        when(teams.findTeam(TEAM_ID)).thenReturn(team);
        when(teams.findMembers(TEAM_ID)).thenReturn(List.of(
                new TeamMember(TEAM_ID, 1, TeamMemberRole.LEADER, null),
                new TeamMember(TEAM_ID, 2, TeamMemberRole.MEMBER, null),
                new TeamMember(TEAM_ID, 3, TeamMemberRole.MEMBER, null),
                new TeamMember(TEAM_ID, 4, TeamMemberRole.MEMBER, null)));

        candidate.setUserId(CANDIDATE_ID);
        candidate.setApplicationId(APPLICATION_ID);
        when(applications.getPendingApplications(TEAM_ID, LEADER_ID)).thenReturn(List.of(candidate));
    }

    @Test
    void bothRoutesRequireLoginAndTeamLeadership() throws Exception {
        mvc.perform(get(URL + "/form")).andExpect(redirectedUrl("/user/login"));
        mvc.perform(post(URL)).andExpect(redirectedUrl("/user/login"));
        verifyNoInteractions(teams, applications, profiles);

        doThrow(new SecurityException()).when(teams).validateLeader(TEAM_ID, LEADER_ID);
        mvc.perform(get(URL + "/form").sessionAttr(USER, leader)).andExpect(status().isForbidden());

        doThrow(new NotTeamMemberException("팀원이 아닙니다."))
                .when(teams).validateLeader(TEAM_ID, LEADER_ID);
        mvc.perform(post(URL).sessionAttr(USER, leader)).andExpect(status().isForbidden());
        verifyNoInteractions(applications, profiles);
    }

    @Test
    void formPreselectsOnlyEligiblePendingApplicant() throws Exception {
        try (var jdbc = mockConstruction(JDBCUtil.class,
                (mock, context) -> when(mock.getConnection()).thenReturn(connection))) {
            mvc.perform(get(URL + "/form").sessionAttr(USER, leader).param("candidateId", "5"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("team/teamBalanceForm"))
                    .andExpect(model().attribute("candidateId", CANDIDATE_ID));
            mvc.perform(get(URL + "/form").sessionAttr(USER, leader).param("candidateId", "99"))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeDoesNotExist("candidateId"));
        }
    }

    @Test
    void currentOnlyAcceptsEmptyCandidateAndReturnsNoComparison() throws Exception {
        givenTimes("M", "N", "N", "N");
        try (var jdbc = mockConstruction(JDBCUtil.class,
                (mock, context) -> when(mock.getConnection()).thenReturn(connection))) {
            TeamBalanceResult result = result(mvc.perform(
                    post(URL).sessionAttr(USER, leader).param("candidateId", "")));
            assertNull(result.getCandidate());
            assertNull(result.getCandidateFitPercent());
            assertEquals(6, result.getDistributions().size());
            assertEquals(3, result.getDistributions().getFirst().getCurrent().getCounts().getLast().getCount());
            assertEquals("현재 팀에서 ‘밤형’ 응답이 3명으로 가장 많아요.",
                    result.getDistributions().getFirst().getExplanation());
            assertTrue(result.getDistributions().stream().allMatch(distribution -> distribution.getAfter() == null));
            verifyNoInteractions(applications, activity);
        }
    }

    @Test
    void candidateFitUsesCurrentMembersAndActivityWhileDistributionShowsAfter() throws Exception {
        givenTimes("M", "N", "N", "N");
        when(profiles.findProfile(connection, CANDIDATE_ID))
                .thenReturn(new StudyProfile(CANDIDATE_ID, "M", "X", null, null, null, null));
        when(activity.calculateOverallActivityMetrics(CANDIDATE_ID))
                .thenReturn(ActivityMetrics.calculate(List.of(AttendanceStatus.PRESENT), 1, 1));
        try (var jdbc = mockConstruction(JDBCUtil.class,
                (mock, context) -> when(mock.getConnection()).thenReturn(connection))) {
            TeamBalanceResult result = result(mvc.perform(
                    post(URL).sessionAttr(USER, leader).param("candidateId", "5")));
            assertEquals(APPLICATION_ID, result.getCandidate().getApplicationId());
            // (학습 시간 25 × 20 + 활동 방식 0 × 15 + 활동 점수 100 × 10) / 45
            assertEquals(33, result.getCandidateFitPercent());
            assertEquals(1, result.getDistributions().getFirst().getCurrent().getCounts().getFirst().getCount());
            assertEquals(2, result.getDistributions().getFirst().getAfter().getCounts().getFirst().getCount());
            assertEquals("후보의 선호는 ‘아침형’입니다. 팀은 ‘밤형’ 응답이 더 많아 이 부분의 선호가 조금 달라요. 정기 모임에 참석할 수 있는 시간대를 합류 전에 맞춰 보세요.",
                    result.getDistributions().getFirst().getExplanation());
            assertEquals(1, result.getDistributions().getLast().getAfter().getCounts().getLast().getCount());
        }
    }

    @Test
    void candidateExplanationUsesSharedPreferencesAndOnlineRecruitmentConditions() throws Exception {
        givenTimes("M", "M", "M", "N");
        teams.findTeam(TEAM_ID).setRegionCode(RegionCode.ONLINE);
        when(profiles.findProfile(connection, CANDIDATE_ID))
                .thenReturn(new StudyProfile(CANDIDATE_ID, "M", "X", null, null, null, null));
        try (var jdbc = mockConstruction(JDBCUtil.class,
                (mock, context) -> when(mock.getConnection()).thenReturn(connection))) {
            TeamBalanceResult result = result(mvc.perform(
                    post(URL).sessionAttr(USER, leader).param("candidateId", "5")));
            assertTrue(result.getDistributions().getFirst().getExplanation().contains("오전 모임에 참여하거나"));
            assertTrue(result.getDistributions().getLast().getExplanation().contains("팀의 비대면 모집 조건과 같아요"));
            assertTrue(result.getDistributions().get(2).getExplanation().contains("후보의 설문 응답이 없어"));
        }
    }

    @Test
    void unavailableOrMalformedCandidateIsRejectedBeforeReadingProfiles() throws Exception {
        mvc.perform(post(URL).sessionAttr(USER, leader).param("candidateId", "99"))
                .andExpect(status().isConflict());
        mvc.perform(post(URL).sessionAttr(USER, leader).param("candidateId", "invalid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(profiles);
    }

    @Test
    void missingResponsesAreCountedAndDatabaseFailureIsReported() throws Exception {
        givenTimes("M", "M", "?", null);
        try (var jdbc = mockConstruction(JDBCUtil.class,
                (mock, context) -> when(mock.getConnection()).thenReturn(connection))) {
            TeamBalanceResult result = result(mvc.perform(post(URL).sessionAttr(USER, leader)));
            assertEquals(2, result.getDistributions().getFirst().getCurrent().getMissing());
            assertEquals(2, result.getDistributions().getFirst().getCurrent().getCounts().getFirst().getCount());
            assertNull(result.getCandidateFitPercent());

            when(profiles.findProfile(connection, LEADER_ID)).thenThrow(new SQLException("조회 실패"));
            mvc.perform(post(URL).sessionAttr(USER, leader))
                    .andExpect(status().isInternalServerError()).andExpect(view().name("error/message"));
        }
    }

    private void givenTimes(String... answers) throws SQLException {
        for (int index = 0; index < answers.length; index++) {
            int memberId = index + 1;
            when(profiles.findProfile(connection, memberId))
                    .thenReturn(new StudyProfile(memberId, answers[index], "O", null, null, null, null));
        }
    }

    private TeamBalanceResult result(ResultActions response) throws Exception {
        return (TeamBalanceResult) response.andExpect(status().isOk())
                .andExpect(view().name("team/teamBalanceResult"))
                .andReturn().getModelAndView().getModel().get("balanceResult");
    }
}
