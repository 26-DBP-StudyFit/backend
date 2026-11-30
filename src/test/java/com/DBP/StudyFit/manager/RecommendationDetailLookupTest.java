package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.dao.CriterionScoreDAO;
import com.DBP.StudyFit.dao.MatchResultDAO;
import com.DBP.StudyFit.dao.RecommendationDAO;
import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.dto.RecommendationTeamRow;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RecommendationDetailLookupTest {
    private static final int MEMBER_ID = 31;
    private static final int RECOMMENDATION_ID = 12;
    private static final int TEAM_ID = 7;

    private final Connection connection = mock(Connection.class);
    private final RecommendationDAO recommendations = mock(RecommendationDAO.class);
    private final MatchResultDAO matches = mock(MatchResultDAO.class);
    private final CriterionScoreDAO criteria = mock(CriterionScoreDAO.class);
    private final StudyProfileManager profiles = mock(StudyProfileManager.class);
    private final TeamManager teams = mock(TeamManager.class);
    private final MatchingManager matching = mock(MatchingManager.class);
    private final ActivityManager activities = mock(ActivityManager.class);
    private final RecommendationManager manager = new RecommendationManager(
            recommendations, matches, criteria, profiles, teams, matching, activities);

    @Test
    void ownerReadsTheStoredResultAndScoresUsingBothKeys() throws SQLException {
        MatchResult result = new MatchResult(RECOMMENDATION_ID, TEAM_ID, new BigDecimal("92.35"), 2);
        RecommendationTeamRow row = new RecommendationTeamRow(result, "알고리즘 스터디",
                "MAJOR_STUDY", "MONDAY", "18:00", "20:00", "서울특별시");
        List<CriterionScore> scores = List.of(
                new CriterionScore("STUDY_TIME", RECOMMENDATION_ID, TEAM_ID, new BigDecimal("90.25")),
                new CriterionScore("ACTIVITY_HISTORY", RECOMMENDATION_ID, TEAM_ID, new BigDecimal("0.00")));
        when(recommendations.existsByIdAndMemberId(connection, RECOMMENDATION_ID, MEMBER_ID)).thenReturn(true);
        when(matches.findById(connection, RECOMMENDATION_ID, TEAM_ID)).thenReturn(Optional.of(row));
        when(criteria.findByMatchResult(connection, RECOMMENDATION_ID, TEAM_ID)).thenReturn(scores);

        assertSame(row, lookup().orElseThrow());
        assertEquals(scores, result.getCriterionScores());
        assertEquals(new BigDecimal("92.35"), result.getTotalScore());
        assertEquals(2, result.getMatchRank());
        verifyNoInteractions(activities);

        InOrder queries = inOrder(recommendations, matches, criteria);
        queries.verify(recommendations).existsByIdAndMemberId(connection, RECOMMENDATION_ID, MEMBER_ID);
        queries.verify(matches).findById(connection, RECOMMENDATION_ID, TEAM_ID);
        queries.verify(criteria).findByMatchResult(connection, RECOMMENDATION_ID, TEAM_ID);
        verifyNoInteractions(profiles, teams, matching);
    }

    @Test
    void missingOrUnownedRecommendationStopsBeforeTeamLookup() throws SQLException {
        when(recommendations.existsByIdAndMemberId(connection, RECOMMENDATION_ID, MEMBER_ID)).thenReturn(false);

        assertTrue(lookup().isEmpty());
        verifyNoInteractions(matches, criteria);
    }

    @Test
    void missingTeamInOwnedRecommendationStopsBeforeCriterionLookup() throws SQLException {
        when(recommendations.existsByIdAndMemberId(connection, RECOMMENDATION_ID, MEMBER_ID)).thenReturn(true);
        when(matches.findById(connection, RECOMMENDATION_ID, TEAM_ID)).thenReturn(Optional.empty());

        assertTrue(lookup().isEmpty());
        verifyNoInteractions(criteria);
    }

    @Test
    void sqlFailureIsPropagated() throws SQLException {
        SQLException failure = new SQLException("query failed");
        when(recommendations.existsByIdAndMemberId(connection, RECOMMENDATION_ID, MEMBER_ID)).thenThrow(failure);

        assertSame(failure, assertThrows(SQLException.class, this::lookup));
        verifyNoInteractions(matches, criteria);
    }

    private Optional<RecommendationTeamRow> lookup() throws SQLException {
        return manager.getMatchResult(connection, MEMBER_ID, RECOMMENDATION_ID, TEAM_ID);
    }
}
