package com.DBP.StudyFit.manager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.TeamDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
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

    public int createTeam(Team team) {
        if (team == null) {
            return -1;
        }
        return teamDAO.createTeam(team);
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
}
