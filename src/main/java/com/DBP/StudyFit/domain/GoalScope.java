package com.DBP.StudyFit.domain;


// TEAM: 팀 전체 목표(소유자 없음), PERSONAL: 팀원 개인 목표(소유자 있음).
// DB에는 문자열(name())로 저장한다.
public enum GoalScope {
    TEAM("팀 목표"),
    PERSONAL("개인 목표");

    private final String label;

    GoalScope(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    // DB·요청 파라미터 문자열 → enum 변환. 비어 있으면 null (기본값 처리는 호출하는 쪽에서 한다).
    public static GoalScope from(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return GoalScope.valueOf(value.trim().toUpperCase());
    }
}