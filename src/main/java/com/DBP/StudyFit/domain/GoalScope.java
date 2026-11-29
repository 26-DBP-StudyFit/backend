package com.DBP.StudyFit.domain;

/**
 * 목표 범위 (FR-D-04).
 * TEAM: 팀 전체 목표(소유자 없음), PERSONAL: 팀원 개인 목표(소유자 있음).
 * DB에는 한 글자 코드(T/P)로 저장한다.
 */
public enum GoalScope {
    TEAM("T", "팀 목표"),
    PERSONAL("P", "개인 목표");

    private final String code;    // activity_goal.goal_scope 컬럼 값
    private final String label;

    GoalScope(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    /** DB 코드('T', 'P') → enum 변환 */
    public static GoalScope fromCode(String code) {
        for (GoalScope scope : values()) {
            if (scope.code.equals(code)) {
                return scope;
            }
        }
        throw new IllegalArgumentException("잘못된 목표 범위 코드: " + code);
    }

    public String getLabel() {
        return label;
    }

    /** DB·요청 파라미터 문자열 → enum 변환. 비어 있으면 null (기본값 처리는 호출하는 쪽에서 한다). */
    public static GoalScope from(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return GoalScope.valueOf(value.trim().toUpperCase());
    }
}