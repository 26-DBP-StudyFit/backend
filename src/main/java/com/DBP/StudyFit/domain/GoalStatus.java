package com.DBP.StudyFit.domain;

 // 목표 달성 상태 (FR-D-04).
 // 달성 여부 변경(achieved: true/false)과 1:1로 대응한다. DB에는 문자열(name())로 저장한다.
public enum GoalStatus {
    IN_PROGRESS("진행 중"),
    COMPLETED("달성");

    private final String label;

    GoalStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    //달성 여부(achieved) → 상태
    public static GoalStatus of(boolean achieved) {
        return achieved ? COMPLETED : IN_PROGRESS;
    }

    // DB 문자열 → enum 변환
    public static GoalStatus from(String value) {
        return value == null ? null : GoalStatus.valueOf(value.trim().toUpperCase());
    }
}