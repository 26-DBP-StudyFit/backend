package com.DBP.StudyFit.domain;

import java.util.List;
import java.util.Objects;

/**
 * 팀원 한 명의 활동 지표: 출석률, 목표 달성률, 활동 점수 (FR-D-06, FR-D-07).
 * DB에 저장하지 않고 요청 때마다 출석 기록과 목표로 계산한다. 값은 바꿀 수 없다.
 *
 * 산출 규칙
 *  - 출석률      = (출석 1 + 지각 0.5 + 결석 0) 합계 ÷ 출석 기록 수      (0.0 ~ 1.0, 기록이 0건이면 null)
 *  - 목표 달성률 = 달성한 목표 수 ÷ 대상 목표 수                        (0.0 ~ 1.0, 대상이 0건이면 null)
 *  - 활동 점수   = (출석률 × 0.5 + 목표 달성률 × 0.5) × 100             (0.0 ~ 100.0, 두 지표가 모두 있을 때만, 아니면 null)
 *
 * 계산할 수 없는 지표는 0이 아니라 null(미집계)이다. 실제 0점(전부 결석 등)과 구별하기 위해서다.
 * 비율은 소수 그대로 두고, 화면에서 퍼센트로 표시할 때 반올림한다.
 */
public class ActivityMetrics {

    private static final double PRESENT_WEIGHT = 1.0;
    private static final double LATE_WEIGHT = 0.5;
    private static final double ABSENT_WEIGHT = 0.0;
    private static final double ATTENDANCE_SCORE_RATIO = 0.5;   // 활동 점수에서 출석률이 차지하는 비중
    private static final double GOAL_SCORE_RATIO = 0.5;         // 활동 점수에서 목표 달성률이 차지하는 비중
    private static final double MAX_SCORE = 100.0;

    private final Double attendanceRate;        // 미집계면 null
    private final Double goalAchievementRate;   // 미집계면 null
    private final Double activityScore;         // 미집계면 null
    private final int attendanceRecordCount;    // 계산에 쓴 출석 기록 수
    private final int goalTotalCount;           // 계산에 쓴 목표 수
    private final int goalAchievedCount;        // 그중 달성한 목표 수

    private ActivityMetrics(Double attendanceRate, Double goalAchievementRate, Double activityScore,
                            int attendanceRecordCount, int goalTotalCount, int goalAchievedCount) {
        this.attendanceRate = attendanceRate;
        this.goalAchievementRate = goalAchievementRate;
        this.activityScore = activityScore;
        this.attendanceRecordCount = attendanceRecordCount;
        this.goalTotalCount = goalTotalCount;
        this.goalAchievedCount = goalAchievedCount;
    }

    /**
     * 출석 상태 목록과 목표 개수로 활동 지표를 계산한다.
     *
     * @param attendanceStatuses 내 출석 기록의 상태들 (null 이면 기록 없음으로 본다)
     * @param goalTotalCount     대상 목표 수
     * @param goalAchievedCount  그중 달성한 목표 수
     * @throws IllegalArgumentException 목표 수가 음수이거나 달성 수가 대상 수보다 큰 경우, 출석 상태에 null 이 있는 경우
     */
    public static ActivityMetrics calculate(List<AttendanceStatus> attendanceStatuses,
                                            int goalTotalCount, int goalAchievedCount) {
        if (goalTotalCount < 0 || goalAchievedCount < 0 || goalAchievedCount > goalTotalCount) {
            throw new IllegalArgumentException("목표 수가 올바르지 않습니다.");
        }

        int attendanceCount = attendanceStatuses == null ? 0 : attendanceStatuses.size();
        Double attendanceRate = null;
        if (attendanceCount > 0) {
            double total = 0;
            for (AttendanceStatus status : attendanceStatuses) {
                total += weightOf(status);
            }
            attendanceRate = total / attendanceCount;
        }

        Double goalRate = goalTotalCount > 0 ? (double) goalAchievedCount / goalTotalCount : null;

        Double score = null;
        if (attendanceRate != null && goalRate != null) {
            score = (attendanceRate * ATTENDANCE_SCORE_RATIO + goalRate * GOAL_SCORE_RATIO) * MAX_SCORE;
        }
        return new ActivityMetrics(attendanceRate, goalRate, score,
                attendanceCount, goalTotalCount, goalAchievedCount);
    }

    private static double weightOf(AttendanceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("출석 상태가 없는 기록이 있습니다.");
        }
        switch (status) {
            case PRESENT:
                return PRESENT_WEIGHT;
            case LATE:
                return LATE_WEIGHT;
            default:
                return ABSENT_WEIGHT;
        }
    }

    /** 출석 기록이나 목표가 하나라도 있으면 true (추천·매칭에서 활동 이력 반영 여부 판단용) */
    public boolean isHasHistory() {
        return attendanceRecordCount > 0 || goalTotalCount > 0;
    }

    /** 세 지표를 모두 계산할 수 있으면 true. false 면 미집계 지표가 있다. */
    public boolean isComplete() {
        return attendanceRate != null && goalAchievementRate != null && activityScore != null;
    }

    public Double getAttendanceRate() {
        return attendanceRate;
    }

    public Double getGoalAchievementRate() {
        return goalAchievementRate;
    }

    public Double getActivityScore() {
        return activityScore;
    }

    public int getAttendanceRecordCount() {
        return attendanceRecordCount;
    }

    public int getGoalTotalCount() {
        return goalTotalCount;
    }

    public int getGoalAchievedCount() {
        return goalAchievedCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ActivityMetrics)) {
            return false;
        }
        ActivityMetrics that = (ActivityMetrics) o;
        return attendanceRecordCount == that.attendanceRecordCount
                && goalTotalCount == that.goalTotalCount
                && goalAchievedCount == that.goalAchievedCount
                && Objects.equals(attendanceRate, that.attendanceRate)
                && Objects.equals(goalAchievementRate, that.goalAchievementRate)
                && Objects.equals(activityScore, that.activityScore);
    }

    @Override
    public int hashCode() {
        return Objects.hash(attendanceRate, goalAchievementRate, activityScore,
                attendanceRecordCount, goalTotalCount, goalAchievedCount);
    }

    @Override
    public String toString() {
        return "ActivityMetrics{attendanceRate=" + attendanceRate
                + ", goalAchievementRate=" + goalAchievementRate
                + ", activityScore=" + activityScore
                + ", attendanceRecordCount=" + attendanceRecordCount
                + ", goalTotalCount=" + goalTotalCount
                + ", goalAchievedCount=" + goalAchievedCount + "}";
    }
}