package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.CriterionScoreDAO;
import com.DBP.StudyFit.dao.MatchResultDAO;
import com.DBP.StudyFit.dao.RecommendationDAO;
import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecommendationRollbackTest {

    @Test
    void commitsAfterAllThreeWritesOnTheSameConnection() throws SQLException {
        Connection connection = mock(Connection.class);
        RecommendationDAO recommendations = mock(RecommendationDAO.class);
        MatchResultDAO matches = mock(MatchResultDAO.class);
        CriterionScoreDAO criteria = mock(CriterionScoreDAO.class);
        RecommendationManager manager = manager(recommendations, matches, criteria);
        List<MatchResult> results = List.of(new MatchResult(0, 3, new BigDecimal("87.50"), 1));
        when(recommendations.insert(connection, 7)).thenReturn(42);

        manager.save(connection, 7, results);

        InOrder order = inOrder(connection, recommendations, matches, criteria);
        order.verify(connection).setAutoCommit(false);
        order.verify(recommendations).insert(connection, 7);
        order.verify(matches).insertAll(connection, 42, results);
        order.verify(criteria).insertAll(connection, 42, results);
        order.verify(connection).commit();
        verify(connection, never()).rollback();
    }

    @Test
    void rollsBackWhenWritingCriterionScoresFails() throws SQLException {
        Connection connection = mock(Connection.class);
        RecommendationDAO recommendations = mock(RecommendationDAO.class);
        MatchResultDAO matches = mock(MatchResultDAO.class);
        CriterionScoreDAO criteria = mock(CriterionScoreDAO.class);
        RecommendationManager manager = manager(recommendations, matches, criteria);
        List<MatchResult> results = List.of(new MatchResult(0, 3, new BigDecimal("87.50"), 1));
        SQLException failure = new SQLException("criterion write failed");
        when(recommendations.insert(connection, 7)).thenReturn(42);
        doThrow(failure).when(criteria).insertAll(connection, 42, results);

        assertSame(failure, assertThrows(SQLException.class, () -> manager.save(connection, 7, results)));

        InOrder order = inOrder(connection, recommendations, matches, criteria);
        order.verify(connection).setAutoCommit(false);
        order.verify(recommendations).insert(connection, 7);
        order.verify(matches).insertAll(connection, 42, results);
        order.verify(criteria).insertAll(connection, 42, results);
        order.verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STUDYFIT_RECOMMENDATION_ORACLE_TEST", matches = "true")
    void rollsBackAllThreeOracleTablesWhenSecondCriterionViolatesPrimaryKey() throws SQLException {
        int memberId = Integer.parseInt(System.getenv("STUDYFIT_TEST_MEMBER_ID"));
        int teamId = Integer.parseInt(System.getenv("STUDYFIT_TEST_TEAM_ID"));

        class TrackingRecommendationDAO extends RecommendationDAO {
            private int insertedId;

            @Override
            public int insert(Connection connection, int ownerId) throws SQLException {
                insertedId = super.insert(connection, ownerId);
                return insertedId;
            }
        }
        TrackingRecommendationDAO recommendations = new TrackingRecommendationDAO();
        RecommendationManager manager = manager(recommendations, new MatchResultDAO(),
                new CriterionScoreDAO());
        BigDecimal score = new BigDecimal("87.50");
        MatchResult result = new MatchResult(0, teamId, score, 1);
        result.getCriterionScores().add(new CriterionScore("STUDY_TIME", 0, teamId, score));
        result.getCriterionScores().add(new CriterionScore("STUDY_TIME", 0, teamId, score));

        try (Connection connection = new JDBCUtil().getConnection()) {
            SQLException failure = assertThrows(SQLException.class,
                    () -> manager.save(connection, memberId, List.of(result)));
            assertEquals(1, failure.getErrorCode());
        }

        int id = recommendations.insertedId;
        assertTrue(id > 0);
        try (Connection connection = new JDBCUtil().getConnection()) {
            assertNoRows(connection,
                    "SELECT COUNT(*) AS row_count FROM recommendation WHERE recommendation_id = ?", id);
            assertNoRows(connection,
                    "SELECT COUNT(*) AS row_count FROM match_result WHERE recommendation_id = ?", id);
            assertNoRows(connection,
                    "SELECT COUNT(*) AS row_count FROM criterion_score WHERE recommendation_id = ?", id);
        }
    }

    private RecommendationManager manager(RecommendationDAO recommendations, MatchResultDAO matches,
                                          CriterionScoreDAO criteria) {
        return new RecommendationManager(recommendations, matches, criteria,
                mock(StudyProfileManager.class), mock(TeamManager.class), mock(MatchingManager.class),
                mock(ActivityManager.class));
    }

    private void assertNoRows(Connection connection, String sql, int recommendationId)
            throws SQLException {
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {recommendationId});
        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            assertTrue(rows.next());
            assertEquals(0, rows.getInt("row_count"));
        }
    }
}
