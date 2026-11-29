package com.DBP.StudyFit.domain;

/**
 * 출석 상태 (FR-D-05).
 * DB에는 한 글자 코드(P/L/A)로 저장한다. '미기록'은 상태가 아니라 출석 기록 자체가 없는 경우다.
 */
public enum AttendanceStatus {
    PRESENT("P", "출석"),
    LATE("L", "지각"),
    ABSENT("A", "결석");

    private final String code;    // attendance_record.attendance_status 컬럼 값
    private final String label;

    AttendanceStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** DB 코드('P', 'L', 'A') → enum 변환 */
    public static AttendanceStatus fromCode(String code) {
        for (AttendanceStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("잘못된 출석 상태 코드: " + code);
    }

    /**
     * 요청 파라미터 문자열(PRESENT/LATE/ABSENT) → enum 변환. 비어 있으면 null.
     * 잘못된 값은 IllegalArgumentException 이므로 호출하는 쪽(Manager 검증)에서 입력 오류로 처리한다.
     */
    public static AttendanceStatus from(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return AttendanceStatus.valueOf(value.trim().toUpperCase());
    }
}