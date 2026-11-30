package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.Study_Category;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamBookmark;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TeamBookmarkDAO {
    // ResultSet 한 행 -> TeamBookmark (+ Team)
    private TeamBookmark map(ResultSet rs) throws SQLException {
        TeamBookmark bookmark = new TeamBookmark();
        bookmark.setTeamId(rs.getInt("team_id"));
        bookmark.setMemberId(rs.getInt("member_id"));
        Timestamp bookmarkedAt = rs.getTimestamp("bookmarked_at");
        bookmark.setCreatedAt(bookmarkedAt == null ? null : bookmarkedAt.toLocalDateTime());

        Team team = new Team();
        team.setTeamId(rs.getInt("team_id"));
        team.setTitle(rs.getString("title"));
        team.setStudyCategory(Study_Category.valueOf(rs.getString("study_category")));
        team.setRegionCode(RegionCode.valueOf(rs.getString("region_code")));
        team.setStudyDay(DayOfWeek.valueOf(rs.getString("preferred_days")));
        team.setPreferredStartTime(toLocalTime(rs.getString("preferred_start_time")));
        team.setPreferredEndTime(toLocalTime(rs.getString("preferred_end_time")));
        bookmark.setTeam(team);

        return bookmark;
    }

    private LocalTime toLocalTime(String time) {
        return time != null ? LocalTime.parse(time, TIME_FMT) : null;
    }

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // 찜 추가
    public int addBookmark(int teamId, int memberId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String insert = "INSERT INTO team_bookmark (team_id, member_id, created_at) "
                + "VALUES (?, ?, SYSTIMESTAMP)";
        jdbcUtil.setSqlAndParameters(insert, new Object[]{teamId, memberId});

        try {
            int result = jdbcUtil.executeUpdate();
            jdbcUtil.commit();
            return result;
        } catch (Exception ex) {
            jdbcUtil.rollback();
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return 0;
    }

    // 찜 해제
    public int deleteBookmark(int teamId, int memberId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String delete = "DELETE FROM team_bookmark WHERE team_id = ? AND member_id = ?";
        jdbcUtil.setSqlAndParameters(delete, new Object[]{teamId, memberId});

        try {
            int result = jdbcUtil.executeUpdate();
            jdbcUtil.commit();
            return result;
        } catch (Exception ex) {
            jdbcUtil.rollback();
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return 0;
    }

    // 이미 찜했는지 확인
    public boolean existsBookmark(int teamId, int memberId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String query = "SELECT COUNT(*) FROM team_bookmark WHERE team_id = ? AND member_id = ?";
        jdbcUtil.setSqlAndParameters(query, new Object[]{teamId, memberId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return false;
    }

    // 내가 찜한 팀 목록 (최근 찜한 순)
    public List<TeamBookmark> findBookmarksByMemberId(int memberId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        StringBuffer query = new StringBuffer();
        query.append("SELECT b.team_id, b.member_id, b.created_at AS bookmarked_at, ");
        query.append("t.title, t.study_category, t.region_code, ");
        query.append("t.preferred_days, t.preferred_start_time, t.preferred_end_time ");
        query.append("FROM team_bookmark b JOIN team t ON t.team_id = b.team_id ");
        query.append("WHERE b.member_id = ? ");
        query.append("ORDER BY b.created_at DESC");

        jdbcUtil.setSqlAndParameters(query.toString(), new Object[]{memberId});

        List<TeamBookmark> list = new ArrayList<>();
        try {
            ResultSet rs = jdbcUtil.executeQuery();
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return list;
    }
}