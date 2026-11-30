package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyCategory;
import com.DBP.StudyFit.domain.Team;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.sql.Timestamp;
import java.sql.ResultSet;

@Component
@Repository
public class TeamDAO {
    private JDBCUtil jdbcUtil = null;

    public TeamDAO() {
        jdbcUtil = new JDBCUtil();
    }

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // LocalTime -> "HH:mm" 문자열 (null이면 null)
    private String toTimeString(LocalTime time) {
        return time != null ? time.format(TIME_FMT) : null;
    }

    // "HH:mm" 문자열 -> LocalTime (null이면 null)
    private LocalTime toLocalTime(String time) {
        return time != null ? LocalTime.parse(time, TIME_FMT) : null;
    }

    private Team map(ResultSet rs) throws SQLException {
        Team team = mapRecruitment(rs);
        team.setDescription(rs.getString("description"));
        team.setTemperature(rs.getDouble("temperature"));
        return team;
    }

    private Team mapRecruitment(ResultSet rs) throws SQLException {
        Team team = new Team();
        team.setTeamId(rs.getInt("team_id"));
        team.setTitle(rs.getString("title"));
        team.setStudyCategory(StudyCategory.valueOf(rs.getString("study_category")));
        team.setRecruitCount(rs.getInt("recruit_count"));
        team.setRegionCode(RegionCode.valueOf(rs.getString("region_code")));
        team.setStudyDay(DayOfWeek.valueOf(rs.getString("preferred_days")));
        team.setPreferredStartTime(toLocalTime(rs.getString("preferred_start_time")));
        team.setPreferredEndTime(toLocalTime(rs.getString("preferred_end_time")));

        Timestamp createdAt = rs.getTimestamp("created_at");
        team.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return team;
    }

    // 팀 생성
    // Connection은 TeamManager가 관리함 (commit / rollback / close 는 Manager에서)
    // 생성된 team_id를 반환하고 team 객체에도 채움
    public int createTeam(Connection conn, Team team) throws SQLException {
        int newTeamId;

        // 오라클 시퀀스에서 다음 팀 ID 조회
        String seqQuery = "SELECT seq_team.NEXTVAL FROM dual";
        try (PreparedStatement ps = conn.prepareStatement(seqQuery);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("팀 ID를 발급하지 못했습니다.");
            }
            newTeamId = rs.getInt(1);
        }

        StringBuffer insert = new StringBuffer();
        insert.append("INSERT INTO team ");
        insert.append("(team_id, title, study_category, recruit_count, region_code, preferred_days, preferred_start_time, preferred_end_time, created_at, description, temperature) ");
        insert.append("VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE, ?, ?)");

        try (PreparedStatement ps = conn.prepareStatement(insert.toString())) {
            ps.setInt(1, newTeamId);
            ps.setString(2, team.getTitle());
            ps.setString(3, team.getStudyCategory().name());
            ps.setInt(4, team.getRecruitCount());
            ps.setString(5, team.getRegionCode().name());
            ps.setString(6, team.getStudyDay().name());
            ps.setString(7, toTimeString(team.getPreferredStartTime())); // LocalTime -> "HH:mm"
            ps.setString(8, toTimeString(team.getPreferredEndTime()));   // LocalTime -> "HH:mm"
            ps.setString(9, team.getDescription());
            ps.setObject(10, team.getTemperature());
            ps.executeUpdate();
        }

        team.setTeamId(newTeamId);
        return newTeamId;
    }

    // ID로 조회
    public Team findTeamById(int teamId) {
        JDBCUtil queryUtil = new JDBCUtil();
        String sql = "SELECT team_id, title, study_category, recruit_count, region_code, "
                + "preferred_days, preferred_start_time, preferred_end_time, "
                + "created_at, description, temperature "
                + "FROM team WHERE team_id = ?";
        queryUtil.setSqlAndParameters(sql, new Object[]{teamId});

        try {
            ResultSet rs = queryUtil.executeQuery();
            return rs != null && rs.next() ? map(rs) : null;
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        } finally {
            queryUtil.close();
        }
    }

    // 팀 전체 조회
    public List<Team> findAllTeams() {
        StringBuffer query = new StringBuffer();
        query.append("SELECT team_id, title, study_category, recruit_count, region_code, ");
        query.append("preferred_days, preferred_start_time, preferred_end_time, created_at, description, temperature ");
        query.append("FROM team");

        jdbcUtil.setSqlAndParameters(query.toString(), null);

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            List<Team> teamList = new ArrayList<>();

            while (rs.next()) {
                teamList.add(map(rs));
            }

            return teamList;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return null;
    }

    public List<Team> findRecommendationCandidates(Connection connection, int memberId)
            throws SQLException {
        String sql = """
                SELECT t.team_id, t.title, t.study_category, t.recruit_count, t.region_code,
                       t.preferred_days, t.preferred_start_time, t.preferred_end_time, t.created_at
                FROM team t
                WHERE t.recruit_count > (
                    SELECT COUNT(*) FROM team_member tm WHERE tm.team_id = t.team_id
                )
                  AND NOT EXISTS (
                    SELECT 1 FROM team_member tm
                    WHERE tm.team_id = t.team_id AND tm.member_id = ?
                  )
                """;

        List<Team> teams = new ArrayList<>();
        JDBCUtil jdbc = new JDBCUtil();
        jdbc.setSqlAndParameters(sql, new Object[] {memberId});
        try (PreparedStatement statement = jdbc.prepareStatement(connection);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                teams.add(mapRecruitment(rows));
            }
        }
        return teams;
    }

    // 수정
    public int updateTeam(Team team) {
        Team existingTeam = findTeamById(team.getTeamId());

        if (existingTeam == null) {
            return 0;
        }

        if (team.getTitle() == null || team.getTitle().trim().isEmpty()) {
            team.setTitle(existingTeam.getTitle());
        }

        if (team.getStudyCategory() == null) {
            team.setStudyCategory(existingTeam.getStudyCategory());
        }

        if (team.getRecruitCount() <= 0) {
            team.setRecruitCount(existingTeam.getRecruitCount());
        }

        if (team.getRegionCode() == null) {
            team.setRegionCode(existingTeam.getRegionCode());
        }

        if (team.getStudyDay() == null) {
            team.setStudyDay(existingTeam.getStudyDay());
        }

        if (team.getPreferredStartTime() == null) {
            team.setPreferredStartTime(existingTeam.getPreferredStartTime());
        }

        if (team.getPreferredEndTime() == null) {
            team.setPreferredEndTime(existingTeam.getPreferredEndTime());
        }

        if (team.getDescription() == null) {
            team.setDescription(existingTeam.getDescription());
        }

        if (team.getTemperature() == null || team.getTemperature() < 0) {
            team.setTemperature(existingTeam.getTemperature());
        }

        StringBuffer query = new StringBuffer();
        query.append("UPDATE team SET ");
        query.append("title = ?, ");
        query.append("study_category = ?, ");
        query.append("recruit_count = ?, ");
        query.append("region_code = ?, ");
        query.append("preferred_days = ?, ");
        query.append("preferred_start_time = ?, ");
        query.append("preferred_end_time = ?, ");
        query.append("description = ?, ");
        query.append("temperature = ?, ");
        query.append("WHERE team_id = ?");

        Object[] parameters = new Object[]{
                team.getTitle(),
                team.getStudyCategory().name(),
                team.getRecruitCount(),
                team.getRegionCode().name(),
                team.getStudyDay().name(),
                toTimeString(team.getPreferredStartTime()),
                toTimeString(team.getPreferredEndTime()),
                team.getDescription(),
                team.getTemperature(),
                team.getTeamId()
        };

        jdbcUtil.setSqlAndParameters(query.toString(), parameters);

        try {
            return jdbcUtil.executeUpdate();
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return 0;
    }

    // 삭제
    public int deleteTeam(Long teamId) {
        StringBuffer query = new StringBuffer();
        query.append("DELETE FROM team ");
        query.append("WHERE team_id = ?");

        Object[] parameters = new Object[]{teamId};

        jdbcUtil.setSqlAndParameters(query.toString(), parameters);

        try {
            return jdbcUtil.executeUpdate();
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return 0;
    }

    // 최신 생성순으로 팀 목록 및 검색
    // 내가 가입한 팀 목록 (홈 화면용, 최근 가입순)
    public List<Team> findTeamsByMemberId(Connection conn, int memberId) throws SQLException {
        String sql = "SELECT t.team_id, t.title, t.study_category, t.recruit_count, t.region_code, "
                + "t.preferred_days, t.preferred_start_time, t.preferred_end_time, t.created_at, "
                + "t.description, t.temperature "
                + "FROM team t JOIN team_member tm ON tm.team_id = t.team_id "
                + "WHERE tm.member_id = ? "
                + "ORDER BY tm.joined_at DESC, t.team_id DESC";

        List<Team> teams = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    teams.add(map(rs));
                }
            }
        }
        return teams;
    }

    public List<Team> searchTeams(Connection conn, String keyword, StudyCategory category,
                                  RegionCode region, boolean recruitingOnly) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT t.team_id, t.title, t.study_category, t.recruit_count, t.region_code, ");
        sql.append("       t.preferred_days, t.preferred_start_time, t.preferred_end_time, t.created_at, ");
        sql.append("       t.description, t.temperature ");
        sql.append("FROM team t WHERE 1 = 1 ");

        List<String> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(t.title) LIKE ? OR LOWER(t.description) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (category != null) {
            sql.append("AND t.study_category = ? ");
            params.add(category.name());
        }
        if (region != null) {
            sql.append("AND t.region_code = ? ");
            params.add(region.name());
        }
        if (recruitingOnly) {
            sql.append("AND (SELECT COUNT(*) FROM team_member tm ");
            sql.append("     JOIN member m ON m.member_id = tm.member_id ");
            sql.append("     WHERE tm.team_id = t.team_id AND m.status = 'A') < t.recruit_count ");
        }
        sql.append("ORDER BY t.created_at DESC, t.team_id DESC");

        List<Team> teams = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    teams.add(map(rs));
                }
            }
        }
        return teams;
    }
}
