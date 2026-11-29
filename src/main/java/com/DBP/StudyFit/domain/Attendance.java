package com.DBP.StudyFit.domain;

import java.time.LocalDateTime;

/**
 * 모임(팀 일정)별 팀원 출석 기록 (FR-D-05).
 * 도메인 클래스 설계: AttendanceRecord (id, schedule, member, status, recordedBy, recordedAt, record())
 *
 * - 한 일정에 한 팀원의 기록은 하나다. 다시 기록하면 같은 기록의 상태를 수정한다.
 * - 기록이 없는 팀원은 '미기록'이며, 이 클래스의 객체로 만들지 않는다.
 */
public class Attendance {

    private Integer attendanceId;
    private TeamSchedule schedule;
    private TeamMember member;       // 출석 대상 팀원
    private AttendanceStatus status;
    private TeamMember recordedBy;   // 기록한 팀장
    private LocalDateTime recordedAt;

    // MyBatis / JDBC 매핑용 기본 생성자
    public Attendance() {
    }

    public Attendance(TeamSchedule schedule, TeamMember member, AttendanceStatus status,
                      TeamMember recordedBy, LocalDateTime recordedAt) {
        this.schedule = schedule;
        this.member = member;
        this.status = status;
        this.recordedBy = recordedBy;
        this.recordedAt = recordedAt;
    }

    /**
     * 출석 상태를 기록(수정)한다. 누가, 언제 기록했는지도 함께 남긴다.
     *
     * @throws IllegalArgumentException actor, status, at 중 하나라도 null 인 경우
     */
    public void record(TeamMember actor, AttendanceStatus status, LocalDateTime at) {
        if (actor == null || status == null || at == null) {
            throw new IllegalArgumentException("기록자, 출석 상태, 기록 시각은 필수입니다.");
        }
        this.recordedBy = actor;
        this.status = status;
        this.recordedAt = at;
    }

    /** 이 기록의 대상이 해당 회원인지 확인 */
    public boolean isFor(Integer memberId) {
        return member != null && member.getMemberId() != null
                && memberId != null && member.getMemberId().longValue() == memberId.longValue();
    }

    public Integer getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(Integer attendanceId) {
        this.attendanceId = attendanceId;
    }

    public TeamSchedule getSchedule() {
        return schedule;
    }

    public void setSchedule(TeamSchedule schedule) {
        this.schedule = schedule;
    }

    public TeamMember getMember() {
        return member;
    }

    public void setMember(TeamMember member) {
        this.member = member;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public TeamMember getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(TeamMember recordedBy) {
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}