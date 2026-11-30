package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.Attendance;
import com.DBP.StudyFit.domain.AttendanceStatus;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamSchedule;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 모임별 출석 기록 DAO (Oracle, JDBCUtil 방식) - FR-D-05.
 *
 * 전제: attendance_record(attendance_id, schedule_id, member_id, attendance_status, recorded_at, team_id),
 *       seq_attendance_record 시퀀스, (schedule_id, member_id) UNIQUE.
 *       (프로젝트 DB 구조 문서에는 회원 컬럼이 member_id2 로 적혀 있지만, 다른 DAO(team_member 등)가 쓰는
 *        member_id 로 작성했다. 실제 컬럼명에 맞춰 SQL 을 확인해야 한다.)
 * attendance_status 는 'P'(출석) / 'L'(지각) / 'A'(결석). 기록자(recordedBy)는 저장하지 않는다.
 *
 * DB 오류는 "결과 없음"으로 숨기지 않고 IllegalStateException 으로 알린다.
 * (쓰기 작업은 rollback 후 던진다.) 조회 결과가 없으면 빈 리스트다.
 * JDBCUtil 은 메서드마다 새로 만든다 (싱글톤 DAO 의 필드에 두지 않는다).
 * 실제 Oracle 환경에서는 실행하지 않았으므로 적용 전 SQL 검증이 필요하다.
 */
@Repository
public class AttendanceDAO {

    /**
     * 일정의 출석 기록을 모두 조회한다. 기록이 없으면 빈 리스트(= 모두 미기록).
     * 돌려주는 Attendance 의 schedule 에는 일정 ID 와 팀, member 에는 팀·회원 ID 만 채워진다.
     */
    public List<Attendance> findBySchedule(Integer scheduleId) {
        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT attendance_id, schedule_id, member_id, attendance_status, recorded_at, team_id " +
                "FROM attendance_record WHERE schedule_id = ? ORDER BY member_id";
        jdbcUtil.setSqlAndParameters(query, new Object[] {scheduleId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            if (rs == null) { // JDBCUtil.executeQuery()는 실패하면 예외 대신 null 을 반환한다.
                throw new IllegalStateException("출석 기록 조회 중 DB 오류가 발생했습니다.");
            }
            List<Attendance> records = new ArrayList<>();
            while (rs.next()) {
                records.add(map(rs));
            }
            return records;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("출석 기록 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 팀에서 한 팀원의 출석 기록을 모두 조회한다. 기록이 없으면 빈 리스트. (활동 지표 계산용, FR-D-06)
     * 돌려주는 Attendance 는 findBySchedule 과 같은 형태로 채워진다.
     *
     * @throws IllegalStateException DB 오류
     */
    public List<Attendance> findByTeamAndUser(Integer teamId, Integer memberId) {
        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT attendance_id, schedule_id, member_id, attendance_status, recorded_at, team_id " +
                "FROM attendance_record WHERE team_id = ? AND member_id = ? ORDER BY schedule_id";
        jdbcUtil.setSqlAndParameters(query, new Object[] {teamId, memberId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            if (rs == null) { // JDBCUtil.executeQuery()는 실패하면 예외 대신 null 을 반환한다.
                throw new IllegalStateException("팀원 출석 기록 조회 중 DB 오류가 발생했습니다.");
            }
            List<Attendance> records = new ArrayList<>();
            while (rs.next()) {
                records.add(map(rs));
            }
            return records;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("팀원 출석 기록 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 회원이 기록된 모든 팀의 출석 기록을 조회한다. 없으면 빈 리스트. (FR-D-07 후보자 통산 지표용)
     * 팀을 가리지 않으므로, 아직 그 팀의 구성원이 아닌 가입 신청자의 활동도 볼 수 있다.
     *
     * @throws IllegalArgumentException memberId 가 null 인 경우
     * @throws IllegalStateException    DB 오류
     */
    public List<Attendance> findByUser(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("출석 기록 조회에는 회원 ID가 필요합니다.");
        }

        JDBCUtil jdbcUtil = new JDBCUtil();
        String query = "SELECT attendance_id, schedule_id, member_id, attendance_status, recorded_at, team_id " +
                "FROM attendance_record WHERE member_id = ? ORDER BY team_id, schedule_id";
        jdbcUtil.setSqlAndParameters(query, new Object[] {memberId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            if (rs == null) { // JDBCUtil.executeQuery()는 실패하면 예외 대신 null 을 반환한다.
                throw new IllegalStateException("회원 출석 기록 조회 중 DB 오류가 발생했습니다.");
            }
            List<Attendance> records = new ArrayList<>();
            while (rs.next()) {
                records.add(map(rs));
            }
            return records;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("회원 출석 기록 조회 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    /**
     * 출석 기록을 한꺼번에 저장한다. 이미 기록된 팀원은 상태를 수정하고, 없으면 새로 등록한다.
     * 전체를 하나의 트랜잭션으로 처리하며, 하나라도 실패하면 전부 rollback 하고 IllegalStateException 을 던진다.
     * 목록이 비어 있으면 DB 를 호출하지 않는다.
     *
     * @throws IllegalArgumentException 일정·팀원·상태·기록 시각이 없는 항목이 있는 경우 (DB 호출 전에 확인)
     */
    public void upsertAll(List<Attendance> attendances) {
        if (attendances == null || attendances.isEmpty()) {
            return;
        }
        for (Attendance attendance : attendances) {
            requireComplete(attendance);
        }

        JDBCUtil jdbcUtil = new JDBCUtil();
        String update = "UPDATE attendance_record SET attendance_status = ?, recorded_at = ? " +
                "WHERE schedule_id = ? AND member_id = ?";
        String insert = "INSERT INTO attendance_record " +
                "(attendance_id, schedule_id, member_id, attendance_status, recorded_at, team_id) " +
                "VALUES (seq_attendance_record.NEXTVAL, ?, ?, ?, ?, ?)";

        try {
            for (Attendance attendance : attendances) {
                Integer scheduleId = attendance.getSchedule().getTeamScheduleId();
                Integer memberId = attendance.getMember().getMemberId();
                String statusCode = attendance.getStatus().getCode();
                Timestamp recordedAt = Timestamp.valueOf(attendance.getRecordedAt());

                jdbcUtil.setSqlAndParameters(update, new Object[] {statusCode, recordedAt, scheduleId, memberId});
                int updated = jdbcUtil.executeUpdate();
                if (updated == 0) { // 기록이 없던 팀원 → 새로 등록
                    Integer teamId = attendance.getSchedule().getTeam().getTeamId();
                    jdbcUtil.setSqlAndParameters(insert,
                            new Object[] {scheduleId, memberId, statusCode, recordedAt, teamId});
                    if (jdbcUtil.executeUpdate() != 1) {
                        throw new IllegalStateException("출석 기록 저장 결과가 올바르지 않습니다.");
                    }
                } else if (updated != 1) {
                    throw new IllegalStateException("출석 기록 수정 결과가 올바르지 않습니다.");
                }
            }
            jdbcUtil.commit();

        } catch (IllegalStateException e) {
            jdbcUtil.rollback();
            throw e;
        } catch (Exception e) {
            jdbcUtil.rollback();
            e.printStackTrace();
            throw new IllegalStateException("출석 기록 저장 중 DB 오류가 발생했습니다.", e);
        } finally {
            jdbcUtil.close();
        }
    }

    private void requireComplete(Attendance attendance) {
        if (attendance == null
                || attendance.getSchedule() == null || attendance.getSchedule().getTeamScheduleId() == null
                || attendance.getSchedule().getTeam() == null
                || attendance.getMember() == null || attendance.getMember().getMemberId() == null
                || attendance.getStatus() == null
                || attendance.getRecordedAt() == null) {
            throw new IllegalArgumentException("출석 기록에는 일정, 팀, 팀원, 출석 상태, 기록 시각이 필요합니다.");
        }
    }

    private Attendance map(ResultSet rs) throws Exception {
        int teamId = rs.getInt("team_id");
        Team team = new Team();
        team.setTeamId(teamId);

        TeamSchedule schedule = new TeamSchedule();
        schedule.setTeamScheduleId(rs.getInt("schedule_id"));
        schedule.setTeam(team);

        Attendance attendance = new Attendance();
        attendance.setAttendanceId(rs.getInt("attendance_id"));
        attendance.setSchedule(schedule);
        attendance.setMember(new TeamMember(teamId, rs.getInt("member_id"), null, null));
        attendance.setStatus(AttendanceStatus.fromCode(rs.getString("attendance_status")));
        attendance.setRecordedAt(rs.getTimestamp("recorded_at").toLocalDateTime());
        return attendance;
    }
}