package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class CriterionScoreDAO {
    public List<CriterionScore> findByMatchResult(Connection connection, int recommendationId,
                                                 int teamId) throws SQLException {
        String sql = """
                SELECT criterion_code, recommendation_id, team_id, score
                FROM criterion_score
                WHERE recommendation_id = ? AND team_id = ?
                ORDER BY criterion_code
                """;
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {recommendationId, teamId});

        List<CriterionScore> scores = new ArrayList<>();
        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                scores.add(new CriterionScore(
                        rows.getString("criterion_code"),
                        rows.getInt("recommendation_id"),
                        rows.getInt("team_id"),
                        rows.getBigDecimal("score")));
            }
        }
        return scores;
    }

    public void insertAll(Connection connection, int recommendationId, List<MatchResult> results)
            throws SQLException {
        String sql = """
                INSERT INTO criterion_score (criterion_code, recommendation_id, team_id, score)
                VALUES (?, ?, ?, ?)
                """;
        JDBCUtil jdbc = new JDBCUtil();
        for (MatchResult result : results) {
            for (CriterionScore criterion : result.getCriterionScores()) {
                jdbc.setSqlAndParameters(sql, new Object[] {
                        criterion.getCriterionCode(), recommendationId, result.getTeamId(),
                        criterion.getScore()
                });
                try (PreparedStatement statement = jdbc.prepareStatement(connection)) {
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("추천 항목별 점수를 저장하지 못했습니다.");
                    }
                }
            }
        }
    }
}
