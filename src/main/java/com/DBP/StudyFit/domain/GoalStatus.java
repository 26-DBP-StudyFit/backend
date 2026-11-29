package com.DBP.StudyFit.domain;

/**
 * 목표 달성 상태 (FR-D-04).
 * 달성 여부 변경(achieved: true/false)과 1:1로 대응한다. DB에는 achieved_flag('Y'/'N')로 저장한다.
 */
public enum GoalStatus {
    IN_PROGRESS("N", "진행 중"),
    COMPLETED("Y", "달성");

    private final String flag;    // activity_goal.achieved_flag 컬럼 값
    private final String label;

    GoalStatus(String flag, String label) {
        this.flag = flag;
        this.label = label;
    }

    public String getFlag() {
        return flag;
    }

    /** DB 플래그('Y', 'N') → enum 변환 */
    public static GoalStatus fromFlag(String flag) {
        for (GoalStatus status : values()) {
            if (status.flag.equals(flag)) {
                return status;
            }
        }
        throw new IllegalArgumentException("잘못된 달성 여부 플래그: " + flag);
    }

    public String getLabel() {
        return label;
    }

    /** 달성 여부(achieved) → 상태 */
    public static GoalStatus of(boolean achieved) {
        return achieved ? COMPLETED : IN_PROGRESS;
    }

    /** DB 문자열 → enum 변환 */
    public static GoalStatus from(String value) {
        return value == null ? null : GoalStatus.valueOf(value.trim().toUpperCase());
    }
}