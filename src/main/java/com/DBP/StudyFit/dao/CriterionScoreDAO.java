package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

@Repository
public class CriterionScoreDAO {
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
