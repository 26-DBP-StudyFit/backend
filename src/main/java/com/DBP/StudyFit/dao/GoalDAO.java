package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.Goal;
import com.DBP.StudyFit.domain.GoalScope;
import com.DBP.StudyFit.domain.GoalStatus;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * 팀·개인 목표 DAO (Oracle, JDBCUtil 방식) - FR-D-04.
 *
 * 전제: activity_goal(goal_id, goal_scope, title, description, due_date, achieved_flag,
 *                     team_id, owner_member_id), seq_activity_goal 시퀀스 (resources/sql/goal.sql 참고)
 * goal_scope 는 'T'(TEAM) / 'P'(PERSONAL), achieved_flag 는 'Y'(달성) / 'N'(진행 중).
 * owner_member_id 는 PERSONAL 목표의 소유자 회원 ID 이고 TEAM 목표는 NULL 이다.
 *
 * DB 오류는 "결과 없음"으로 숨기지 않고 IllegalStateException 으로 알린다.
 * (쓰기 작업은 rollback 후 던진다.) 조회 결과가 없으면 빈 리스트 / null 이다.
 * JDBCUtil 은 메서드마다 새로 만든다 (싱글톤 DAO 의 필드에 두지 않는다).
 * 실제 Oracle 환경에서는 실행하지 않았으므로 적용 전 SQL 검증이 필요하다.
 */
@Repository
public class GoalDAO {

    private static final String SELECT_COLUMNS =
            "goal_id, goal_scope, title, description, due_date, achieved_flag, team_id, owner_member_id";

    /**
     * 팀의 목표를 마감일 순으로 조회한다. 없으면 빈 리스트.
     * TEAM 은 팀 전체 목표, PERSONAL 은 memberId 가 소유한 개인 목표만 조회한다.
     *
     * @param memberId PERSONAL 일 때 필수(로그인 사용자), TEAM 일 때는 사용하지 않는다.
     */
    public List<Goal> findByScope(Integer teamId, GoalScope scope, Integer memberId) {
        if (scope == GoalScope.PERSONAL && memberId == null) {
            throw new IllegalArgumentException("개인 목표 조회에는 회원 ID가 필요합니다.");
        }

        JDBCUtil jdbcUtil = new JDBCUtil();
        StringBuffer query = new StringBuffer();
        query.append("SELECT ").append(SELECT_COLUMNS).append(" FROM activity_goal ");
        query.append("WHERE team_id = ? AND goal_scope = ? ");

        Object[] parameters;
        if (scope == GoalScope.PERSONAL) {
            query.append("AND owner_member_id = ? ");
            parameters = new Object[] {teamId, scope.getCode(), memberId};
        } else {
            parameters = new Object[] {teamId, scope.getCode()};
        }
        query.append("ORDER BY due_date, goal_id");
        jdbcUtil.setSqlAndParameters(query.toString(), parameters);

        try {
            ResultSet rs = queryOrThrow(jdbcUtil, "목표 목록 조회");
            List<Goal> goals = new ArrayList<>();
            while (rs.next()) {
                goals.add(map(rs));
            }
            return goals;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("목표 목록 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /** 목표 한 건을 조회한다. 없으면 null. (달성 변경 전에 teamId, scope, 소유자를 확보할 때 사용) */
    public Goal findById(Integer goalId) {
        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT " + SELECT_COLUMNS + " FROM activity_goal WHERE goal_id = ?";
        jdbcUtil.setSqlAndParameters(query, new Object[] {goalId});

        try {
            ResultSet rs = queryOrThrow(jdbcUtil, "목표 조회");
            return rs.next() ? map(rs) : null;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("목표 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 활동 지표(목표 달성률) 계산에 쓸 목표를 조회한다. 없으면 빈 리스트. (FR-D-06)
     * 대상은 "그 팀의 팀 목표 전체 + memberId 가 소유한 개인 목표"이다. 다른 팀원의 개인 목표는 포함하지 않는다.
     *
     * @throws IllegalArgumentException memberId 가 null 인 경우
     * @throws IllegalStateException    DB 오류
     */
    public List<Goal> findForActivityMetrics(Integer teamId, Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("활동 지표 조회에는 회원 ID가 필요합니다.");
        }

        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT " + SELECT_COLUMNS + " FROM activity_goal " +
                "WHERE team_id = ? AND (goal_scope = ? OR (goal_scope = ? AND owner_member_id = ?)) " +
                "ORDER BY due_date, goal_id";
        jdbcUtil.setSqlAndParameters(query, new Object[] {
                teamId, GoalScope.TEAM.getCode(), GoalScope.PERSONAL.getCode(), memberId});

        try {
            ResultSet rs = queryOrThrow(jdbcUtil, "활동 지표용 목표 조회");
            List<Goal> goals = new ArrayList<>();
            while (rs.next()) {
                goals.add(map(rs));
            }
            return goals;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("활동 지표용 목표 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 회원의 전체 활동 지표(목표 달성률) 계산에 쓸 목표를 조회한다. 없으면 빈 리스트. (FR-D-07 후보자 통산 지표용)
     * 대상은 "회원이 속한 모든 팀의 팀 목표 + memberId 가 소유한 개인 목표"이다.
     * 다른 팀원의 개인 목표는 포함하지 않는다.
     *
     * @throws IllegalArgumentException memberId 가 null 인 경우
     * @throws IllegalStateException    DB 오류
     */
    public List<Goal> findForActivityMetricsByUser(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("활동 지표 조회에는 회원 ID가 필요합니다.");
        }

        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT " + SELECT_COLUMNS + " FROM activity_goal " +
                "WHERE (goal_scope = ? AND team_id IN (SELECT team_id FROM team_member WHERE member_id = ?)) " +
                "OR (goal_scope = ? AND owner_member_id = ?) " +
                "ORDER BY due_date, goal_id";
        jdbcUtil.setSqlAndParameters(query, new Object[] {
                GoalScope.TEAM.getCode(), memberId, GoalScope.PERSONAL.getCode(), memberId});

        try {
            ResultSet rs = queryOrThrow(jdbcUtil, "회원 전체 활동 지표용 목표 조회");
            List<Goal> goals = new ArrayList<>();
            while (rs.next()) {
                goals.add(map(rs));
            }
            return goals;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("회원 전체 활동 지표용 목표 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 목표를 저장한다. 시퀀스로 새 goalId 를 받아 INSERT 후 commit 하고,
     * goal 에 goalId 를 채워서 반환한다. 새 목표는 항상 진행 중('N')으로 저장된다.
     * 실패하면 rollback 후 IllegalStateException.
     */
    public Integer insert(Goal goal) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        try {
            jdbcUtil.setSqlAndParameters("SELECT seq_activity_goal.NEXTVAL FROM dual", null);
            ResultSet rs = queryOrThrow(jdbcUtil, "목표 번호 생성");
            if (!rs.next()) {
                throw new IllegalStateException("목표 번호를 생성하지 못했습니다.");
            }
            int newGoalId = rs.getInt(1);

            StringBuffer insert = new StringBuffer();
            insert.append("INSERT INTO activity_goal ");
            insert.append("(goal_id, goal_scope, title, description, due_date, achieved_flag, team_id, owner_member_id) ");
            insert.append("VALUES (?, ?, ?, ?, ?, ?, ?, ?)");

            Integer ownerMemberId = goal.getOwner() == null ? null : goal.getOwner().getMemberId();
            Object[] parameters = new Object[] {
                    newGoalId,
                    goal.getScope().getCode(),
                    goal.getTitle(),
                    goal.getDescription(),              // null 이면 JDBCUtil.executeUpdate 가 NULL 로 처리
                    Date.valueOf(goal.getDueDate()),
                    GoalStatus.IN_PROGRESS.getFlag(),
                    goal.getTeam().getTeamId(),
                    ownerMemberId                       // TEAM 목표는 NULL
            };
            jdbcUtil.setSqlAndParameters(insert.toString(), parameters);
            if (jdbcUtil.executeUpdate() != 1) {
                throw new IllegalStateException("목표 저장 결과가 올바르지 않습니다.");
            }
            jdbcUtil.commit();

            goal.setGoalId(newGoalId);
            return newGoalId;

        } catch (IllegalStateException e) {
            jdbcUtil.rollback();
            throw e;
        } catch (Exception e) {
            jdbcUtil.rollback();
            e.printStackTrace();
            throw new IllegalStateException("목표 저장 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 목표의 달성 여부를 변경한다.
     * 변경되면 true, 해당 목표가 없으면 false. DB 오류는 rollback 후 IllegalStateException.
     */
    public boolean updateAchievement(Integer goalId, boolean achieved) {
        JDBCUtil jdbcUtil = new JDBCUtil();
        String update = "UPDATE activity_goal SET achieved_flag = ? WHERE goal_id = ?";
        jdbcUtil.setSqlAndParameters(update,
                new Object[] {GoalStatus.of(achieved).getFlag(), goalId});

        try {
            int count = jdbcUtil.executeUpdate();
            if (count != 1) {
                jdbcUtil.rollback();
                return false;
            }
            jdbcUtil.commit();
            return true;
        } catch (Exception e) {
            jdbcUtil.rollback();
            e.printStackTrace();
            throw new IllegalStateException("목표 달성 여부 변경 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    // JDBCUtil.executeQuery()는 실패하면 예외 대신 null 을 반환하므로 여기서 예외로 바꾼다.
    private ResultSet queryOrThrow(JDBCUtil jdbcUtil, String what) {
        ResultSet rs = jdbcUtil.executeQuery();
        if (rs == null) {
            throw new IllegalStateException(what + " 중 DB 오류가 발생했습니다.");
        }
        return rs;
    }

    private Goal map(ResultSet rs) throws Exception {
        Integer teamId = rs.getInt("team_id");
        Team team = new Team();
        team.setTeamId(teamId);

        TeamMember owner = null;
        Number ownerMemberId = (Number) rs.getObject("owner_member_id");
        if (ownerMemberId != null) {
            owner = new TeamMember(teamId, ownerMemberId.intValue(), null, null);
        }

        Goal goal = new Goal();
        goal.setGoalId(rs.getInt("goal_id"));
        goal.setTeam(team);
        goal.setOwner(owner);
        goal.setScope(GoalScope.fromCode(rs.getString("goal_scope")));
        goal.setTitle(rs.getString("title"));
        goal.setDescription(rs.getString("description"));
        goal.setDueDate(rs.getDate("due_date").toLocalDate());
        goal.setStatus(GoalStatus.fromFlag(rs.getString("achieved_flag")));
        return goal;
    }
}