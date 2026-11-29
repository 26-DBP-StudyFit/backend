package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.dto.RecommendationTeamRow;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MatchResultDAO {
    private static final String TEAM_RESULT_QUERY = """
                SELECT mr.recommendation_id, mr.team_id, mr.total_score, mr.match_rank,
                       t.title, t.study_category, t.preferred_days, t.preferred_start_time,
                       t.preferred_end_time, t.region_code
                FROM match_result mr
                JOIN team t ON t.team_id = mr.team_id
                """;

    public Optional<RecommendationTeamRow> findById(Connection connection, int recommendationId,
                                                    int teamId) throws SQLException {
        String sql = TEAM_RESULT_QUERY + "WHERE mr.recommendation_id = ? AND mr.team_id = ?";
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {recommendationId, teamId});

        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? Optional.of(mapTeamResult(rows)) : Optional.empty();
        }
    }

    public List<RecommendationTeamRow> findTop(Connection connection, int recommendationId,
                                               int limit) throws SQLException {
        String sql = TEAM_RESULT_QUERY + """
                WHERE mr.recommendation_id = ?
                ORDER BY mr.match_rank, mr.team_id
                FETCH FIRST ? ROWS ONLY
                """;
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {recommendationId, limit});

        List<RecommendationTeamRow> results = new ArrayList<>();
        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                results.add(mapTeamResult(rows));
            }
        }
        return results;
    }

    private RecommendationTeamRow mapTeamResult(ResultSet row) throws SQLException {
        MatchResult result = new MatchResult(
                row.getInt("recommendation_id"),
                row.getInt("team_id"),
                row.getBigDecimal("total_score"),
                row.getInt("match_rank"));
        return new RecommendationTeamRow(
                result,
                row.getString("title"),
                row.getString("study_category"),
                row.getString("preferred_days"),
                row.getString("preferred_start_time"),
                row.getString("preferred_end_time"),
                RegionCode.valueOf(row.getString("region_code")).getDisplayName());
    }

    public void insertAll(Connection connection, int recommendationId, List<MatchResult> results)
            throws SQLException {
        String sql = """
                INSERT INTO match_result (recommendation_id, team_id, total_score, match_rank)
                VALUES (?, ?, ?, ?)
                """;
        JDBCUtil jdbc = new JDBCUtil();
        for (MatchResult result : results) {
            jdbc.setSqlAndParameters(sql, new Object[] {
                    recommendationId, result.getTeamId(), result.getTotalScore(), result.getMatchRank()
            });
            try (PreparedStatement statement = jdbc.prepareStatement(connection)) {
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("팀별 추천 결과를 저장하지 못했습니다.");
                }
            }
        }
    }
}
