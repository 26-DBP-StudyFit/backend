package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.AttendanceDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
import com.DBP.StudyFit.domain.Attendance;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamMemberRole;
import com.DBP.StudyFit.domain.TeamSchedule;
import com.DBP.StudyFit.dto.AttendanceForm;
import com.DBP.StudyFit.dto.AttendanceInput;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 모임별 출석 조회·기록 (FR-D-05).
 * 일정 조회(TeamScheduleManager)와 팀장 확인(TeamManager.validateLeader)은 호출하는 Controller 에서 먼저 한다.
 * 이 클래스는 넘겨받은 일정과 팀원 목록을 기준으로 출석 화면 구성, 입력 검증, 저장을 맡는다.
 *
 * 입력 오류 키 규칙 (View 가 이 키로 오류를 찾는다):
 *   attendanceEntries            : 저장할 출석 상태를 하나도 고르지 않음
 *   attendanceEntries[i].memberId: 팀원이 아니거나(다른 팀 회원 포함) 같은 팀원이 중복됨
 *   attendanceEntries[i].status  : 올바르지 않은 출석 상태
 *   (i 는 제출한 목록의 0부터 시작하는 순번)
 * 상태를 고르지 않은 줄(미기록)은 검사·저장 대상에서 제외한다. 기존 기록은 그대로 둔다.
 *
 * 예외
 *   IllegalStateException DB 오류 (저장 중이면 DAO 가 이미 전체를 롤백했다)
 */
@Service
public class AttendanceManager {

    private final AttendanceDAO attendanceDAO;
    private final TeamMemberDAO teamMemberDAO;

    public AttendanceManager(AttendanceDAO attendanceDAO, TeamMemberDAO teamMemberDAO) {
        this.attendanceDAO = attendanceDAO;
        this.teamMemberDAO = teamMemberDAO;
    }

    // ---------------------------------------------------------------- 조회

    /**
     * 출석 화면에 보여줄 팀원 목록(이름 포함, 팀장 먼저)을 조회한다.
     *
     * @throws IllegalStateException DB 오류
     */
    public List<TeamMember> getMembers(Integer teamId) {
        try (Connection conn = new JDBCUtil().getConnection()) {
            return teamMemberDAO.findMembersByTeamId(conn, teamId);
        } catch (SQLException e) {
            throw new IllegalStateException("팀원 목록 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /**
     * 일정의 출석 입력 폼을 만든다. 팀원마다 한 줄이 있고(members 순서), 기존 기록이 있으면 그 상태를,
     * 기록이 없는 팀원은 빈 상태("")를 채운다. (미기록 표시)
     *
     * @throws IllegalStateException DB 오류
     */
    public AttendanceForm getAttendanceSheet(TeamSchedule schedule, List<TeamMember> members) {
        Map<Integer, AttendanceStatus> recorded = new HashMap<>();
        for (Attendance attendance : attendanceDAO.findBySchedule(schedule.getTeamScheduleId())) {
            recorded.put(attendance.getMember().getMemberId(), attendance.getStatus());
        }

        List<AttendanceInput> entries = new ArrayList<>();
        for (TeamMember member : members) {
            AttendanceStatus status = recorded.get(member.getMemberId());
            entries.add(new AttendanceInput(member.getMemberId(), status == null ? "" : status.name()));
        }
        return new AttendanceForm(schedule.getTeamScheduleId(), entries);
    }

    // ---------------------------------------------------------------- 저장

    /**
     * 입력값을 검증하고, 통과하면 출석을 한꺼번에 저장한다(기존 기록은 수정, 없으면 등록).
     * 팀장 확인(validateLeader)은 먼저 호출해야 한다. 기록자는 userId(로그인한 팀장)이다.
     *
     * @param members 일정이 속한 팀의 팀원 목록 (getMembers 결과)
     * @return 입력 오류 맵. 비어 있으면 저장 성공. 오류가 있으면 DAO 를 호출하지 않았다.
     * @throws IllegalStateException 저장 실패 (이미 전체 롤백된 상태)
     */
    public Map<String, String> saveAttendance(TeamSchedule schedule, Integer userId,
                                              List<TeamMember> members, AttendanceForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Map<Integer, TeamMember> memberById = new HashMap<>();
        for (TeamMember member : members) {
            memberById.put(member.getMemberId(), member);
        }

        List<AttendanceInput> entries = form == null ? null : form.getAttendanceEntries();
        List<Attendance> toSave = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        TeamMember recorder = new TeamMember(schedule.getTeam().getTeamId(), userId,
                TeamMemberRole.LEADER, null);

        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
                AttendanceInput entry = entries.get(i);
                if (entry == null || entry.isBlank()) {
                    continue; // 미기록: 검사·저장 대상 아님
                }

                TeamMember member = entry.getMemberId() == null ? null : memberById.get(entry.getMemberId());
                if (member == null) {
                    errors.put(key(i, "memberId"), "이 팀의 팀원이 아닙니다.");
                } else if (!seen.add(entry.getMemberId())) {
                    errors.put(key(i, "memberId"), "같은 팀원이 중복되었습니다.");
                }

                AttendanceStatus status = parseStatus(entry.getStatus());
                if (status == null) {
                    errors.put(key(i, "status"), "올바른 출석 상태를 선택해 주세요.");
                }

                if (member != null && status != null && !errors.containsKey(key(i, "memberId"))) {
                    Attendance attendance = new Attendance();
                    attendance.setSchedule(schedule);
                    attendance.setMember(member);
                    attendance.record(recorder, status, now);
                    toSave.add(attendance);
                }
            }
        }

        if (errors.isEmpty() && toSave.isEmpty()) {
            errors.put("attendanceEntries", "저장할 출석 상태를 선택해 주세요.");
        }
        if (!errors.isEmpty()) {
            return errors;
        }

        attendanceDAO.upsertAll(toSave);
        return errors;
    }

    // ---------------------------------------------------------------- 내부

    private static String key(int index, String field) {
        return "attendanceEntries[" + index + "]." + field;
    }

    // 잘못된 값은 null 로 돌려주고, 입력 오류로 처리한다.
    private static AttendanceStatus parseStatus(String value) {
        try {
            return AttendanceStatus.from(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}