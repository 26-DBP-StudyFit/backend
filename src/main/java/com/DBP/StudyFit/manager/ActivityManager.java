package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.dao.AttendanceDAO;
import com.DBP.StudyFit.dao.GoalDAO;
import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.Attendance;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.Goal;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 팀원의 출석률·목표 달성률·활동 점수 산출 (FR-D-06, FR-D-07).
 * 팀원 여부 확인(TeamManager.validateMember)은 호출하는 Controller 에서 먼저 한다.
 * 점수 계산 규칙은 ActivityMetrics 도메인에 있고, 이 클래스는 데이터를 모아 넘기는 일만 한다.
 *
 * 계산할 수 없는 지표는 0이 아니라 null(미집계)로 돌아온다. 이유는 getShortageMessage() 로 안내문을 만든다.
 *
 * 예외
 *   IllegalArgumentException 팀 ID 또는 회원 ID 가 없는 경우
 *   IllegalStateException    DB 오류
 */
@Service
public class ActivityManager {

    private final AttendanceDAO attendanceDAO;
    private final GoalDAO goalDAO;

    public ActivityManager(AttendanceDAO attendanceDAO, GoalDAO goalDAO) {
        this.attendanceDAO = attendanceDAO;
        this.goalDAO = goalDAO;
    }

    /**
     * 팀에서 한 팀원의 활동 지표를 계산한다.
     * 출석은 그 팀에서 내가 기록된 출석, 목표는 그 팀의 팀 목표 전체와 내 개인 목표가 대상이다.
     * 기록이 없는 지표는 null(미집계)이고, 그 지표로 만드는 활동 점수도 null 이다.
     *
     * @throws IllegalArgumentException teamId 또는 userId 가 null 인 경우
     * @throws IllegalStateException    DB 오류
     */
    public ActivityMetrics calculateActivityMetrics(Integer teamId, Integer userId) {
        if (teamId == null || userId == null) {
            throw new IllegalArgumentException("팀 ID와 회원 ID가 필요합니다.");
        }

        List<AttendanceStatus> statuses = new ArrayList<>();
        for (Attendance attendance : attendanceDAO.findByTeamAndUser(teamId, userId)) {
            statuses.add(attendance.getStatus());
        }

        List<Goal> goals = goalDAO.findForActivityMetrics(teamId, userId);
        int achieved = 0;
        for (Goal goal : goals) {
            if (goal.isCompleted()) {
                achieved++;
            }
        }

        return ActivityMetrics.calculate(statuses, goals.size(), achieved);
    }

    /**
     * 미집계 지표가 있으면 화면에 보여줄 안내문을, 모두 계산됐으면 null 을 돌려준다.
     * 안내문은 "0점"이 아니라 "계산할 수 없음"임을 알리기 위한 것이다.
     */
    public String getShortageMessage(ActivityMetrics metrics) {
        if (metrics == null || metrics.isComplete()) {
            return null;
        }
        if (!metrics.isHasHistory()) {
            return "아직 출석 기록과 목표가 없어 활동 지표를 계산할 수 없습니다.";
        }
        if (metrics.getAttendanceRate() == null) {
            return "출석 기록이 없어 출석률과 활동 점수는 미집계입니다.";
        }
        return "달성 대상 목표가 없어 목표 달성률과 활동 점수는 미집계입니다.";
    }
}