package com.DBP.StudyFit.dto;

/**
 * 출석 폼의 한 줄(팀원 ID · 출석 상태). (FR-D-05)
 * 잘못된 입력도 화면에 그대로 되돌려 보여줘야 하므로 상태는 String 으로 받고,
 * 검증과 변환은 AttendanceManager 에서 한다.
 */
public class AttendanceInput {
    private Integer memberId;     // 출석 대상 팀원의 회원 ID (TeamMember.memberId 와 같은 타입)
    private String status;     // PRESENT / LATE / ABSENT, 비어 있으면 미기록

    public AttendanceInput() {
    }

    public AttendanceInput(Integer memberId, String status) {
        this.memberId = memberId;
        this.status = status;
    }

    /** 출석 상태를 고르지 않은 줄(미기록)이면 true. 저장 대상에서 제외한다. */
    public boolean isBlank() {
        return status == null || status.trim().isEmpty();
    }

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}