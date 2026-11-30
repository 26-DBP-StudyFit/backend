package com.DBP.StudyFit.manager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.TeamDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyCategory;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.exception.NotTeamMemberException;
import org.springframework.stereotype.Service;

@Service
public class TeamManager {
    private final TeamDAO teamDAO;
    private final TeamMemberDAO teamMemberDAO;

    public TeamManager(TeamDAO teamDAO, TeamMemberDAO teamMemberDAO) {

        this.teamDAO = teamDAO;
        this.teamMemberDAO = teamMemberDAO;
    }

    public int createTeam(Team team, int userId) throws SQLException {
        /* 한 트랜잭션으로
         *  1) team INSERT
         *  2) 생성자를 team_member에 LEADER로 INSERT
         * 하나라도 실패하면(SQLException, RuntimeException 모두) 둘 다 rollback 한다.
         */
        if (team == null) {
            throw new IllegalArgumentException("팀 정보가 없습니다.");
        }

        try (Connection conn = new JDBCUtil().getConnection()) {
            conn.setAutoCommit(false);
            try {
                int teamId = teamDAO.createTeam(conn, team);

                int inserted = teamMemberDAO.insertLeader(conn, teamId, userId);
                if (inserted != 1) {
                    throw new IllegalStateException("팀장 등록에 실패했습니다.");
                }

                conn.commit();

                return teamId;
            } catch (SQLException | RuntimeException e) {
                conn.rollback(); // 실패 → 팀도 팀장 등록도 취소
                throw e;
            }
        }
    }

    public Team findTeam(int teamId) {
        return teamDAO.findTeamById(teamId);
    }

    public List<Team> findRecommendationCandidates(Connection connection, int memberId)
            throws SQLException {
        return teamDAO.findRecommendationCandidates(connection, memberId);
    }

    public List<TeamMember> findMembers(Connection connection, int teamId) throws SQLException {
        return teamMemberDAO.findMembersByTeamId(connection, teamId);
    }

    public List<TeamMember> findMembers(int teamId) {
        try (Connection connection = new JDBCUtil().getConnection()) {
            return findMembers(connection, teamId);
        } catch (SQLException e) {
            throw new IllegalStateException("팀원 목록을 조회하지 못했습니다.", e);
        }
    }

    /** 해당 팀의 구성원이면 소속 정보를 돌려주고, 아니면 NotTeamMemberException 을 던진다. */
    public TeamMember validateMember(Integer teamId, Integer userId) {
        return teamMemberDAO.findByTeamIdAndMemberId(teamId, userId)
                .orElseThrow(() -> new NotTeamMemberException("해당 팀의 구성원만 이용할 수 있습니다."));
    }

    /** 팀장이면 소속 정보를 돌려준다. 팀원이 아니면 NotTeamMemberException, 팀장이 아니면 SecurityException. */
    public TeamMember validateLeader(Integer teamId, Integer userId) {
        TeamMember member = validateMember(teamId, userId);
        if (!member.isLeader()) {
            throw new SecurityException("팀장만 이용할 수 있습니다.");
        }
        return member;
    }

    // 팀 상세용
    public Team getTeam(int teamId) {
        Team team = teamDAO.findTeamById(teamId);
        if (team == null) {
            throw new IllegalStateException("존재하지 않는 팀입니다.");
        }
        return team;
    }

    // 이미 팀원인 지 검사
    public boolean isMember(List<TeamMember> members, Integer userId) {
        if (userId == null) {
            return false;
        }
        return members.stream().anyMatch(m -> userId.equals(m.getMemberId()));
    }

    // 팀장인지 검사 (isMember와 같은 방식)
    public boolean isLeader(List<TeamMember> members, Integer userId) {
        if (userId == null) {
            return false;
        }
        return members.stream().anyMatch(m -> userId.equals(m.getMemberId()) && m.isLeader());
    }

    // 내가 가입한 팀 목록 (홈 화면용)
    public List<Team> findMyTeams(int userId) {
        try (Connection conn = new JDBCUtil().getConnection()) {
            return teamDAO.findTeamsByMemberId(conn, userId);
        } catch (SQLException e) {
            throw new IllegalStateException("내 팀 목록을 불러오지 못했습니다.", e);
        }
    }

    // 팀 목록·검색
    // 매개변수는 검색 조건
    public List<Team> searchTeams(String keyword, StudyCategory category, RegionCode region,
                                  boolean recruitingOnly) {
        try (Connection conn = new JDBCUtil().getConnection()) {
            return teamDAO.searchTeams(conn, keyword, category, region, recruitingOnly);
        } catch (SQLException e) {
            throw new IllegalStateException("팀 목록을 불러오지 못했습니다.", e);
        }
    }

    // 목록 화면용: teamId → 현재 팀원 수 구하기
    public Map<Integer, Integer> countMembers(List<Team> teams) {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = new JDBCUtil().getConnection()) {
            for (Team team : teams) {
                counts.put(team.getTeamId(), teamMemberDAO.countByTeamId(conn, team.getTeamId()));
            }
            return counts;
        } catch (SQLException e) {
            throw new IllegalStateException("팀원 수를 조회하지 못했습니다.", e);
        }
    }
}
