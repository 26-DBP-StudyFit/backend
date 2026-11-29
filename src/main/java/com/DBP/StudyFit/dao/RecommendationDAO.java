package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.Recommendation;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class RecommendationDAO {
    public boolean existsByIdAndMemberId(Connection connection, int recommendationId, int memberId)
            throws SQLException {
        String sql = """
                SELECT recommendation_id
                FROM recommendation
                WHERE recommendation_id = ? AND member_id = ?
                """;
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {recommendationId, memberId});

        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            return rows.next();
        }
    }

    public Optional<Recommendation> findLatestByMemberId(Connection connection, int memberId)
            throws SQLException {
        String sql = """
                SELECT recommendation_id, created_at, member_id
                FROM recommendation
                WHERE member_id = ?
                ORDER BY created_at DESC, recommendation_id DESC
                FETCH FIRST 1 ROW ONLY
                """;
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {memberId});

        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                return Optional.empty();
            }
            return Optional.of(new Recommendation(
                    rows.getInt("recommendation_id"),
                    rows.getTimestamp("created_at").toLocalDateTime(),
                    rows.getInt("member_id")));
        }
    }

    public int insert(Connection connection, int memberId) throws SQLException {
        String sql = """
                INSERT INTO recommendation (member_id, created_at)
                VALUES (?, SYSDATE)
                """;
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {memberId});

        try (PreparedStatement statement = jdbc.prepareStatement(connection, "RECOMMENDATION_ID")) {
            if (statement.executeUpdate() != 1) {
                throw new SQLException("추천 실행 행을 저장하지 못했습니다.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    int recommendationId = keys.getInt(1);
                    if (recommendationId > 0) {
                        return recommendationId;
                    }
                }
                throw new SQLException("생성된 추천 ID를 조회하지 못했습니다.");
            }
        }
    }
}
