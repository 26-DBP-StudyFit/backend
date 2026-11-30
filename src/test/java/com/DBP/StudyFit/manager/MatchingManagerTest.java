package com.DBP.StudyFit.manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.MatchCriterion;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.ProfileComparison;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamMemberRole;
import com.DBP.StudyFit.dto.MatchEvaluation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchingManagerTest {
    private static final int USER_ID = 1;
    private static final int TEAM_ID = 20;

    private final StudyProfileManager profiles = mock(StudyProfileManager.class);
    private final TeamManager teams = mock(TeamManager.class);
    private final MatchingManager manager = new MatchingManager(profiles, teams);
    private final Team team = new Team();

    @BeforeEach
    void setUp() {
        team.setTeamId(TEAM_ID);
        when(teams.findTeam(TEAM_ID)).thenReturn(team);
    }

    @Test
    void scoresCompleteAgreementAndCompleteDisagreement() {
        when(teams.findMembers(TEAM_ID)).thenReturn(List.of(member(2)));
        when(profiles.findProfile(USER_ID))
                .thenReturn(new StudyProfile(USER_ID, "M", "O", "P", "L", "H", "T"));
        when(profiles.findProfile(2)).thenReturn(
                new StudyProfile(2, "M", "O", "P", "L", "H", "T"),
                new StudyProfile(2, "N", "X", "F", "H", "L", "A"));

        MatchResult agreement = manager.calculateMatch(USER_ID, TEAM_ID).getMatchResult();
        MatchResult disagreement = manager.calculateMatch(USER_ID, team).getMatchResult();

        assertEquals(new BigDecimal("100.00"), agreement.getTotalScore());
        assertEquals(new BigDecimal("0.00"), disagreement.getTotalScore());
        assertEquals(6, agreement.getCriterionScores().size());
        assertEquals(6, disagreement.getCriterionScores().size());
        assertTrue(disagreement.getCriterionScores().stream()
                .allMatch(score -> new BigDecimal("0.00").equals(score.getScore())));
        assertEquals(TEAM_ID, agreement.getTeamId());
        assertEquals(0, agreement.getRecommendationId());
        assertEquals(0, agreement.getMatchRank());
        assertTrue(agreement.getCriterionScores().stream().allMatch(
                score -> score.getRecommendationId() == 0 && score.getTeamId() == TEAM_ID));
    }

    @Test
    void reweightsAvailableCriteriaAndUsesExplicitOnlineRecruitment() {
        team.setRegionCode(RegionCode.ONLINE);
        when(teams.findMembers(TEAM_ID))
                .thenReturn(List.of(member(USER_ID), member(2), member(3), member(4), member(5)));
        when(profiles.findProfile(USER_ID))
                .thenReturn(new StudyProfile(USER_ID, " n ", "X", null, "H", "M", "T"));
        when(profiles.findProfile(2)).thenReturn(new StudyProfile(2, "M", "O", "P", "H", "L", "T"));
        when(profiles.findProfile(3)).thenReturn(new StudyProfile(3, "N", "X", "F", "M", "M", "T"));
        when(profiles.findProfile(4)).thenReturn(new StudyProfile(4, "N", "X", "P", "L", "H", "A"));

        MatchEvaluation result = manager.calculateMatch(USER_ID, TEAM_ID);

        assertEquals(new BigDecimal("69.61"), result.getMatchResult().getTotalScore());
        assertEquals(5, result.getMatchResult().getCriterionScores().size());
        assertEquals(4, result.getTeamSnapshot().getMemberCount());
        assertEquals(3, result.getTeamSnapshot().getProfiledMemberCount());
        assertEquals(Map.of("M", 1, "N", 2),
                result.getTeamSnapshot().responsesFor(MatchCriterion.STUDY_TIME));

        ProfileComparison planning = comparison(result, MatchCriterion.PLANNING_STYLE);
        assertNull(planning.getScore());
        assertEquals(Map.of("P", 2, "F", 1), planning.getTeamValues());

        ProfileComparison mode = comparison(result, MatchCriterion.ACTIVITY_MODE);
        assertEquals(ProfileComparison.Source.TEAM_RECRUITMENT, mode.getSource());
        assertEquals(Map.of("X", 1), mode.getTeamValues());
        assertEquals(new BigDecimal("100.00"), mode.getScore());

        verify(profiles, times(1)).findProfile(USER_ID);
    }

    @Test
    void averagesTiedAnswersAndIgnoresUnknownCodes() {
        team.setRegionCode(RegionCode.SEOUL);
        when(teams.findMembers(TEAM_ID)).thenReturn(List.of(member(2), member(3), member(4)));
        when(profiles.findProfile(USER_ID))
                .thenReturn(new StudyProfile(USER_ID, null, "X", null, null, null, null));
        when(profiles.findProfile(2)).thenReturn(new StudyProfile(2, null, "X", null, null, null, null));
        when(profiles.findProfile(3)).thenReturn(new StudyProfile(3, null, "O", null, null, null, null));
        when(profiles.findProfile(4)).thenReturn(new StudyProfile(4, null, "?", null, null, null, null));

        MatchEvaluation result = manager.calculateMatch(USER_ID, TEAM_ID);

        ProfileComparison mode = comparison(result, MatchCriterion.ACTIVITY_MODE);
        assertEquals(ProfileComparison.Source.TEAM_PROFILES, mode.getSource());
        assertEquals(Map.of("X", 1, "O", 1), mode.getTeamValues());
        assertEquals(new BigDecimal("50.00"), mode.getScore());
        assertEquals(new BigDecimal("50.00"), result.getMatchResult().getTotalScore());
        assertEquals(1, result.getMatchResult().getCriterionScores().size());
    }

    @Test
    void leavesScoreAbsentWhenNoCriterionCanBeCompared() {
        team.setStudyDay(DayOfWeek.MONDAY);
        team.setPreferredStartTime(LocalTime.of(9, 0));
        team.setPreferredEndTime(LocalTime.of(11, 0));
        when(teams.findMembers(TEAM_ID)).thenReturn(List.of(member(2)));
        when(profiles.findProfile(USER_ID))
                .thenReturn(new StudyProfile(USER_ID, "M", null, null, null, null, null));
        when(profiles.findProfile(2)).thenReturn(new StudyProfile(2, null, "O", null, null, null, null));

        MatchEvaluation result = manager.calculateMatch(USER_ID, TEAM_ID);

        assertNull(result.getMatchResult().getTotalScore());
        assertTrue(result.getMatchResult().getCriterionScores().isEmpty());
        assertEquals(6, result.getComparisons().size());
        assertTrue(result.getComparisons().stream().allMatch(item -> item.getScore() == null));
        assertEquals("M", comparison(result, MatchCriterion.STUDY_TIME).getMemberValue());
        assertTrue(comparison(result, MatchCriterion.STUDY_TIME).getTeamValues().isEmpty());
    }

    @Test
    void includesRealZeroAndExcludesMissingActivityFromWeightedScore() throws SQLException {
        Connection connection = mock(Connection.class);
        StudyProfile profile = new StudyProfile(USER_ID, "M", null, null, null, null, "T");
        StudyProfile teammate = new StudyProfile(2, "M", null, null, null, null, "A");
        when(teams.findMembers(TEAM_ID)).thenReturn(List.of(member(2)));
        when(teams.findMembers(connection, TEAM_ID)).thenReturn(List.of(member(2)));
        when(profiles.findProfile(USER_ID)).thenReturn(profile);
        when(profiles.findProfile(2)).thenReturn(teammate);
        when(profiles.findProfile(connection, 2)).thenReturn(teammate);

        MatchResult missing = manager.calculateMatch(USER_ID, team, ActivityMetrics.calculate(List.of(), 0, 0)).getMatchResult();
        MatchResult zero = manager.calculateMatch(USER_ID, team, ActivityMetrics.calculate(List.of(AttendanceStatus.ABSENT), 1, 0)).getMatchResult();
        MatchResult available = manager.calculateMatch(
                connection, profile, team, ActivityMetrics.calculate(List.of(AttendanceStatus.PRESENT), 10, 7)).getMatchResult();

        assertEquals(new BigDecimal("50.00"), missing.getTotalScore());
        assertEquals(2, missing.getCriterionScores().size());
        assertEquals(new BigDecimal("40.00"), zero.getTotalScore());
        assertEquals(3, zero.getCriterionScores().size());
        assertEquals("ACTIVITY_HISTORY", zero.getCriterionScores().getLast().getCriterionCode());
        assertEquals(new BigDecimal("0.00"), zero.getCriterionScores().getLast().getScore());
        assertEquals(new BigDecimal("57.00"), available.getTotalScore());
        assertEquals("ACTIVITY_HISTORY", available.getCriterionScores().getLast().getCriterionCode());
        assertEquals(new BigDecimal("85.00"), available.getCriterionScores().getLast().getScore());
    }

    @Test
    void recommendationMatchingPropagatesTeamProfileReadFailure() throws SQLException {
        Connection connection = mock(Connection.class);
        StudyProfile profile = new StudyProfile(USER_ID, "M", "O", "P", "L", "H", "T");
        SQLException failure = new SQLException("team profile read failed");
        when(teams.findMembers(connection, TEAM_ID)).thenReturn(List.of(member(2)));
        when(profiles.findProfile(connection, 2)).thenThrow(failure);

        assertSame(failure, assertThrows(SQLException.class,
                () -> manager.calculateMatch(connection, profile, team)));
        verify(profiles, never()).findProfile(USER_ID);
    }

    private static TeamMember member(int userId) {
        return new TeamMember(TEAM_ID, userId, TeamMemberRole.MEMBER, null);
    }

    private static ProfileComparison comparison(MatchEvaluation result, MatchCriterion criterion) {
        return result.getComparisons().stream()
                .filter(item -> item.getCriterion() == criterion)
                .findFirst()
                .orElseThrow();
    }
}
