package com.DBP.StudyFit.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 모임별 출석 기록 폼 (FR-D-05). 출석 화면(edit.jsp)의 입력값을 담는다.
 * 기록자는 받지 않는다 (세션의 로그인 사용자 = 팀장만 사용).
 * 입력 오류나 저장 오류가 나면 이 객체를 그대로 다시 화면에 전달해 제출값을 유지한다.
 */
public class AttendanceForm {
    private Integer scheduleId;
    private List<AttendanceInput> attendanceEntries = new ArrayList<>();

    public AttendanceForm() {
    }

    public AttendanceForm(Integer scheduleId, List<AttendanceInput> attendanceEntries) {
        this.scheduleId = scheduleId;
        this.attendanceEntries = attendanceEntries;
    }

    public Integer getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Integer scheduleId) {
        this.scheduleId = scheduleId;
    }

    public List<AttendanceInput> getAttendanceEntries() {
        return attendanceEntries;
    }

    public void setAttendanceEntries(List<AttendanceInput> attendanceEntries) {
        this.attendanceEntries = attendanceEntries;
    }
}