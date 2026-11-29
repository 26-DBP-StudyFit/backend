package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.TeamScheduleDAO;
import com.DBP.StudyFit.dao.TeamMemberDAO;
import com.DBP.StudyFit.domain.TeamSchedule;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.dto.ScheduleDTO;
import com.DBP.StudyFit.exception.ScheduleChangeNotAllowedException;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TeamScheduleManager {

    // TEAM_SCHEDULE 컬럼 길이
    private static final int MAX_TITLE = 200;
    private static final int MAX_LOCATION = 200;
    private static final int MAX_RECURRENCE_RULE = 500;

    private final TeamScheduleDAO teamScheduleDAO;
    private final TeamMemberDAO teamMemberDAO;

    public TeamScheduleManager(TeamScheduleDAO teamScheduleDAO, TeamMemberDAO teamMemberDAO) {
        this.teamScheduleDAO = teamScheduleDAO;
        this.teamMemberDAO = teamMemberDAO;
    }

    public List<TeamSchedule> getSchedules(int teamId, Integer memberId) {
        requireMember(teamId, memberId);

        LocalDateTime now = LocalDateTime.now();
        List<TeamSchedule> schedules = new ArrayList<>();
        for (ScheduleDTO dto : teamScheduleDAO.findByTeamId(teamId)) {
            TeamSchedule schedule = toDomain(dto);
            schedule.refreshStatus(now);
            schedules.add(schedule);
        }
        return schedules;
    }
    // 해당 팀의 팀장인지 확인 (화면에서 "일정 등록" 버튼 노출 여부 판단용)
    public boolean isLeader(int teamId, int memberId) {
        return teamMemberDAO.isLeader(teamId, memberId);
    }

    public Integer createSchedule(TeamSchedule schedule, Integer memberId) {
        if (schedule == null || schedule.getTeam() == null) {
            throw new IllegalArgumentException("팀 정보가 없습니다.");
        }

        TeamMember member = requireMember(schedule.getTeam().getTeamId(), memberId);
        if (!member.isLeader()) {
            throw new SecurityException("팀장만 일정을 등록할 수 있습니다.");
        }

        normalize(schedule);
        validate(schedule);

        ScheduleDTO dto = toDTO(schedule);
        teamScheduleDAO.insert(dto);
        return dto.getTeamScheduleId();
    }

    private TeamMember requireMember(int teamId, Integer memberId) {
        // 주의: TeamMemberDAO의 이 메서드는 DB 오류가 나도 Optional.empty()를 반환한다.
        return teamMemberDAO.findByTeamIdAndMemberId(teamId, memberId)
                .orElseThrow(() -> new SecurityException("해당 팀의 팀원이 아닙니다."));
    }

    // 앞뒤 공백 제거, 빈 문자열은 null로 통일
    private void normalize(TeamSchedule schedule) {
        schedule.setTitle(blankToNull(schedule.getTitle()));
        schedule.setLocation(blankToNull(schedule.getLocation()));
        schedule.setRecurrenceRule(blankToNull(schedule.getRecurrenceRule()));
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validate(TeamSchedule schedule) {
        if (schedule.getTitle() == null) {
            throw new IllegalArgumentException("일정 제목을 입력해 주세요.");
        }
        if (schedule.getTitle().length() > MAX_TITLE) {
            throw new IllegalArgumentException("일정 제목은 " + MAX_TITLE + "자 이내로 입력해 주세요.");
        }
        if (schedule.getScheduleType() == null) {
            throw new IllegalArgumentException("일정 유형을 선택해 주세요.");
        }
        if (schedule.getStartAt() == null || schedule.getEndAt() == null) {
            throw new IllegalArgumentException("시작 시각과 종료 시각을 입력해 주세요.");
        }
        if (!schedule.isValidPeriod()) {
            throw new IllegalArgumentException("종료 시각은 시작 시각보다 늦어야 합니다.");
        }
        if (schedule.getLocation() != null && schedule.getLocation().length() > MAX_LOCATION) {
            throw new IllegalArgumentException("장소는 " + MAX_LOCATION + "자 이내로 입력해 주세요.");
        }
        if (schedule.getRecurrenceRule() != null
                && schedule.getRecurrenceRule().length() > MAX_RECURRENCE_RULE) {
            throw new IllegalArgumentException("반복 규칙은 " + MAX_RECURRENCE_RULE + "자 이내로 입력해 주세요.");
        }
        if (!schedule.isValidRecurrence()) {
            switch (schedule.getScheduleType()) {
                case REGULAR:
                    throw new IllegalArgumentException("정기 일정은 반복 규칙을 입력해야 합니다.");
                case AD_HOC:
                    throw new IllegalArgumentException("수시 일정에는 반복 규칙을 입력할 수 없습니다.");
                default:
                    throw new IllegalArgumentException("일정 유형과 반복 규칙이 맞지 않습니다.");
            }
        }
    }

    // DTO → 도메인. Team은 조회 비용을 줄이기 위해 teamId만 채운다.
    private TeamSchedule toDomain(ScheduleDTO dto) {
        Team team = new Team();
        team.setTeamId(dto.getTeamId());

        TeamSchedule schedule = new TeamSchedule(team, dto.getTitle(), dto.getStartAt(), dto.getEndAt(),
                dto.getLocation(), dto.getScheduleType(), dto.getRecurrenceRule());
        schedule.setTeamScheduleId(dto.getTeamScheduleId());
        schedule.setCreatedAt(dto.getCreatedAt());
        return schedule;
    }

    // 도메인 → DTO (등록용). scheduleId는 insert 후 채워지고, createdAt은 DB 기본값을 쓴다.
    private ScheduleDTO toDTO(TeamSchedule schedule) {
        ScheduleDTO dto = new ScheduleDTO();
        dto.setTeamId(schedule.getTeam().getTeamId());
        dto.setTitle(schedule.getTitle());
        dto.setStartAt(schedule.getStartAt());
        dto.setEndAt(schedule.getEndAt());
        dto.setLocation(schedule.getLocation());
        dto.setScheduleType(schedule.getScheduleType());
        dto.setRecurrenceRule(schedule.getRecurrenceRule());
        return dto;
    }

    public TeamSchedule getSchedule(Integer scheduleId) {
        ScheduleDTO dto;
        try {
            dto = teamScheduleDAO.findById(scheduleId);
        } catch (RuntimeException e) {
            throw new IllegalStateException("일정 조회 중 DB 오류가 발생했습니다.", e);
        }
        if (dto == null) {
            throw new IllegalArgumentException("일정을 찾을 수 없습니다.");
        }
        TeamSchedule schedule = toDomain(dto);
        schedule.refreshStatus(LocalDateTime.now());
        return schedule;
    }

    // ---------------------------------------------------------------- 일정 수정·삭제 (FR-D-03, FR-D-08)

    public void validateScheduleChange(TeamSchedule schedule) {
        schedule.refreshStatus(LocalDateTime.now());
        switch (schedule.getStatus()) {
            case IN_PROGRESS:
                throw new ScheduleChangeNotAllowedException("진행 중인 일정은 수정하거나 삭제할 수 없습니다.");
            case ENDED:
                throw new ScheduleChangeNotAllowedException("종료된 일정은 수정하거나 삭제할 수 없습니다.");
            default:
                break;
        }
    }

    public Integer updateSchedule(TeamSchedule changes, Integer memberId) {
        if (changes == null || changes.getTeamScheduleId() == null) {
            throw new IllegalArgumentException("수정할 일정 정보가 없습니다.");
        }

        TeamSchedule existing = getSchedule(changes.getTeamScheduleId());
        Integer teamId = existing.getTeam().getTeamId();
        requireLeader(teamId, memberId);
        validateScheduleChange(existing);

        changes.setTeam(existing.getTeam());   // 팀은 요청값이 아니라 기존 일정 기준
        normalize(changes);
        validate(changes);

        ScheduleDTO dto = toDTO(changes);
        dto.setTeamScheduleId(existing.getTeamScheduleId());
        int updated;
        try {
            updated = teamScheduleDAO.update(dto);
        } catch (RuntimeException e) {
            throw new IllegalStateException("일정 수정 중 DB 오류가 발생했습니다.", e);
        }
        if (updated == 0) { // 확인과 수정 사이에 다른 사람이 삭제한 경우
            throw new IllegalArgumentException("일정을 찾을 수 없습니다.");
        }
        return teamId;
    }

    public Integer deleteSchedule(Integer scheduleId, Integer memberId) {
        TeamSchedule existing = getSchedule(scheduleId);
        Integer teamId = existing.getTeam().getTeamId();
        requireLeader(teamId, memberId);
        validateScheduleChange(existing);

        int deleted;
        try {
            deleted = teamScheduleDAO.delete(scheduleId);
        } catch (RuntimeException e) {
            throw new IllegalStateException("일정 삭제 중 DB 오류가 발생했습니다.", e);
        }
        if (deleted == 0) {
            throw new IllegalArgumentException("일정을 찾을 수 없습니다.");
        }
        return teamId;
    }

    private void requireLeader(int teamId, Integer memberId) {
        TeamMember member = requireMember(teamId, memberId);
        if (!member.isLeader()) {
            throw new SecurityException("팀장만 일정을 수정하거나 삭제할 수 있습니다.");
        }
    }
}