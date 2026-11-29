package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.dao.GoalDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
import com.DBP.StudyFit.domain.Goal;
import com.DBP.StudyFit.domain.GoalScope;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.dto.GoalForm;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 팀·개인 목표 조회·생성·달성 여부 변경 (FR-D-04).
 * 팀원 여부 확인(TeamManager.validateMember)은 호출하는 Controller 에서 하고,
 * 이 클래스는 목표 범위별 권한(팀장/소유자)을 확인한다.
 *
 * 권한 규칙
 *   TEAM     목표: 팀장만 생성·달성 변경
 *   PERSONAL 목표: 팀원 누구나 자기 목표를 생성하고, 소유자 본인만 달성 변경
 *
 * 입력 오류 키 규칙 (View 가 이 키로 오류를 찾는다):
 *   title        : 제목 오류 (필수, 200자 이내)
 *   description  : 설명 오류 (2000자 이내)
 *   dueDate      : 마감일 오류 (필수)
 *
 * 예외
 *   SecurityException        권한 없음 (Controller 에서 403)
 *   IllegalArgumentException 입력 값 자체가 잘못됨(scope 누락) / 목표를 찾을 수 없음
 *   IllegalStateException    DB 오류 (DAO 가 이미 롤백했다)
 */
@Service
public class GoalManager {
    static final int MAX_TITLE = 200;
    static final int MAX_DESCRIPTION = 2000;

    private final GoalDAO goalDAO;
    private final TeamMemberDAO teamMemberDAO;

    public GoalManager(GoalDAO goalDAO, TeamMemberDAO teamMemberDAO) {
        this.goalDAO = goalDAO;
        this.teamMemberDAO = teamMemberDAO;
    }

    // ---------------------------------------------------------------- 조회

    /**
     * 팀의 목표 목록을 마감일 순으로 조회한다. 없으면 빈 목록.
     * 개인 목표는 userId(로그인 사용자) 소유의 목표만 조회한다.
     *
     * @throws IllegalStateException DB 오류
     */
    public List<Goal> getGoals(Integer teamId, GoalScope scope, Integer userId) {
        requireScope(scope);
        return goalDAO.findByScope(teamId, scope, scope == GoalScope.PERSONAL ? userId : null);
    }

    /**
     * 목표 한 건을 조회한다. (달성 변경 전에 teamId, scope, 소유자를 확보할 때 사용)
     *
     * @throws IllegalArgumentException 목표가 없는 경우
     * @throws IllegalStateException    DB 오류
     */
    public Goal getGoal(Integer goalId) {
        Goal goal = goalDAO.findById(goalId);
        if (goal == null) {
            throw new IllegalArgumentException("목표를 찾을 수 없습니다.");
        }
        return goal;
    }

    // ---------------------------------------------------------------- 권한

    /** 해당 범위의 목표를 생성할 수 있는지 확인한다. (화면의 생성 폼 표시 여부 판단용) */
    public boolean canCreateGoal(Integer teamId, GoalScope scope, Integer userId) {
        requireScope(scope);
        Optional<TeamMember> member = findMember(teamId, userId);
        if (!member.isPresent()) {
            return false;
        }
        return scope == GoalScope.PERSONAL || member.get().isLeader();
    }

    /**
     * 목표 생성 권한이 없으면 SecurityException 을 던진다.
     *
     * @throws SecurityException 팀원이 아니거나, 팀 목표를 팀장이 아닌 팀원이 만들려는 경우
     */
    public void validateCreatePermission(Integer teamId, GoalScope scope, Integer userId) {
        requireScope(scope);
        Optional<TeamMember> member = findMember(teamId, userId);
        if (!member.isPresent()) {
            throw new SecurityException("해당 팀의 팀원이 아닙니다.");
        }
        if (scope == GoalScope.TEAM && !member.get().isLeader()) {
            throw new SecurityException("팀 목표는 팀장만 등록할 수 있습니다.");
        }
    }

    /**
     * 목표의 달성 여부를 바꿀 권한이 없으면 SecurityException 을 던진다.
     *
     * @throws SecurityException 팀원이 아니거나, 팀 목표를 팀장이 아닌 팀원이, 개인 목표를 소유자가 아닌 팀원이 바꾸려는 경우
     */
    public void validateManagePermission(Goal goal, Integer userId) {
        Optional<TeamMember> member = findMember(goal.getTeam().getTeamId(), userId);
        if (!member.isPresent()) {
            throw new SecurityException("해당 팀의 팀원이 아닙니다.");
        }
        if (goal.isTeamGoal()) {
            if (!member.get().isLeader()) {
                throw new SecurityException("팀 목표는 팀장만 변경할 수 있습니다.");
            }
        } else if (!goal.isOwnedBy(userId)) {
            throw new SecurityException("개인 목표는 본인만 변경할 수 있습니다.");
        }
    }

    // ---------------------------------------------------------------- 생성

    /**
     * 입력값을 검증하고, 통과하면 목표를 저장한다. 권한 확인(validateCreatePermission)은 먼저 호출해야 한다.
     * 개인 목표의 소유자는 userId(로그인 사용자)이고, 팀 목표는 소유자가 없다.
     *
     * @return 입력 오류 맵. 비어 있으면 저장 성공. 오류가 있으면 DAO 를 호출하지 않았다.
     * @throws IllegalStateException 저장 실패 (이미 롤백된 상태)
     */
    public Map<String, String> createGoal(Integer teamId, GoalScope scope, Integer userId, GoalForm form) {
        requireScope(scope);
        Map<String, String> errors = new LinkedHashMap<>();
        String title = blankToNull(form == null ? null : form.getTitle());
        String description = blankToNull(form == null ? null : form.getDescription());
        validate(title, description, form == null ? null : form.getDueDate(), errors);
        if (!errors.isEmpty()) {
            return errors;
        }

        Team team = new Team();
        team.setTeamId(teamId);
        TeamMember creator = new TeamMember(teamId, userId.longValue(), null, null);
        TeamMember owner = (scope == GoalScope.PERSONAL) ? creator : null;

        goalDAO.insert(new Goal(team, owner, creator, title, description, scope, form.getDueDate()));
        return errors;
    }

    private void validate(String title, String description, LocalDate dueDate, Map<String, String> errors) {
        if (title == null) {
            errors.put("title", "목표 제목을 입력해 주세요.");
        } else if (title.length() > MAX_TITLE) {
            errors.put("title", "목표 제목은 " + MAX_TITLE + "자 이내로 입력해 주세요.");
        }
        if (description != null && description.length() > MAX_DESCRIPTION) {
            errors.put("description", "설명은 " + MAX_DESCRIPTION + "자 이내로 입력해 주세요.");
        }
        if (dueDate == null) {
            errors.put("dueDate", "마감일을 입력해 주세요.");
        }
    }

    // ---------------------------------------------------------------- 달성 여부 변경

    /**
     * 목표의 달성 여부를 변경한다. 권한 확인(validateManagePermission)은 먼저 호출해야 한다.
     *
     * @throws IllegalStateException DB 오류, 또는 변경할 목표가 사라진 경우
     */
    public void updateAchievement(Integer goalId, boolean achieved) {
        if (!goalDAO.updateAchievement(goalId, achieved)) {
            throw new IllegalStateException("목표 달성 여부 변경에 실패했습니다.");
        }
    }

    // ---------------------------------------------------------------- 내부

    private static void requireScope(GoalScope scope) {
        if (scope == null) {
            throw new IllegalArgumentException("목표 범위가 필요합니다.");
        }
    }

    // DB 오류는 DAO 가 IllegalStateException 으로 던지므로 "팀원 아님(empty)"과 섞이지 않는다.
    private Optional<TeamMember> findMember(Integer teamId, Integer userId) {
        return teamMemberDAO.findByTeamIdAndMemberId(teamId, userId);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}