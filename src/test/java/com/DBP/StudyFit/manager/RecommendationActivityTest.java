package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.CriterionScoreDAO;
import com.DBP.StudyFit.dao.MatchResultDAO;
import com.DBP.StudyFit.dao.RecommendationDAO;
import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.StudyType;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamMemberRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RecommendationActivityTest {
    private static final int MEMBER_ID = 7;
    private static final int RECOMMENDATION_ID = 4;

    private final Connection connection = mock(Connection.class);
    private final RecommendationDAO recommendations = mock(RecommendationDAO.class);
    private final MatchResultDAO matches = mock(MatchResultDAO.class);
    private final CriterionScoreDAO criteria = mock(CriterionScoreDAO.class);
    private final StudyProfileManager profiles = mock(StudyProfileManager.class);
    private final TeamManager teams = mock(TeamManager.class);
    private final ActivityManager activities = mock(ActivityManager.class);

    @BeforeEach
    void setUp() throws SQLException {
        StudyProfile profile = new StudyProfile(MEMBER_ID, "M", "O", "P", "L", "H", "T");
        profile.setStudyType(new StudyType());
        when(profiles.findProfile(connection, MEMBER_ID)).thenReturn(profile);
        when(profiles.findProfile(connection, 8))
                .thenReturn(new StudyProfile(8, "M", null, null, null, null, null));

        Team first = new Team();
        first.setTeamId(20);
        Team second = new Team();
        second.setTeamId(21);
        when(teams.findRecommendationCandidates(connection, MEMBER_ID)).thenReturn(List.of(first, second));
        when(teams.findMembers(connection, 20))
                .thenReturn(List.of(new TeamMember(20, 8, TeamMemberRole.LEADER, null)));
        when(teams.findMembers(connection, 21))
                .thenReturn(List.of(new TeamMember(21, 8, TeamMemberRole.LEADER, null)));
        when(recommendations.insert(connection, MEMBER_ID)).thenReturn(RECOMMENDATION_ID);
    }

    @Test
    void optedInRecommendationFetchesOnceAndSavesZeroActivityForEachTeam() throws SQLException {
        when(activities.calculateOverallActivityMetrics(MEMBER_ID))
                .thenReturn(ActivityMetrics.calculate(List.of(AttendanceStatus.ABSENT), 1, 0));

        assertEquals(RecommendationManager.Outcome.SAVED, recommend(true));

        verify(activities).calculateOverallActivityMetrics(MEMBER_ID);
        verify(criteria).insertAll(eq(connection), eq(RECOMMENDATION_ID), assertArg(results -> {
            assertEquals(List.of(20, 21), results.stream().map(result -> result.getTeamId()).toList());
            for (var result : results) {
                assertEquals(new BigDecimal("66.67"), result.getTotalScore());
                assertEquals("ACTIVITY_HISTORY", result.getCriterionScores().getLast().getCriterionCode());
                assertEquals(new BigDecimal("0.00"), result.getCriterionScores().getLast().getScore());
            }
        }));
    }

    @Test
    void optedOutRecommendationUsesBaseScoresWithoutFetchingMetrics() throws SQLException {
        assertEquals(RecommendationManager.Outcome.SAVED, recommend(false));

        verifyNoInteractions(activities);
        verify(criteria).insertAll(eq(connection), eq(RECOMMENDATION_ID), assertArg(results -> {
            for (var result : results) {
                assertEquals(new BigDecimal("100.00"), result.getTotalScore());
                assertFalse(result.getCriterionScores().stream()
                        .anyMatch(score -> "ACTIVITY_HISTORY".equals(score.getCriterionCode())));
            }
        }));
    }

    private RecommendationManager.Outcome recommend(boolean applyActivity) throws SQLException {
        try (var ignored = mockConstruction(JDBCUtil.class,
                (jdbc, context) -> when(jdbc.getConnection()).thenReturn(connection))) {
            RecommendationManager manager = new RecommendationManager(recommendations, matches, criteria,
                    profiles, teams, new MatchingManager(profiles, teams), activities);
            return manager.recommendTeams(MEMBER_ID, applyActivity);
        }
    }
}
