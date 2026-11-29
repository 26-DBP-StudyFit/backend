package com.DBP.StudyFit.dao;

import com.DBP.StudyFit.dto.ScheduleDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

// 팀 일정 DAO (MyBatis) - SQL은 resources/mapper/ScheduleMapper.xml
@Mapper
public interface TeamScheduleDAO {

    /** 팀의 전체 일정을 시작 시각 순으로 조회 */
    List<ScheduleDTO> findByTeamId(@Param("teamId") Integer teamId);

    /** 일정 등록. scheduleId는 시퀀스(SEQ_SCHEDULE)로 채워져 dto에 반환된다. */
    int insert(ScheduleDTO schedule);

    ScheduleDTO findById(@Param("teamScheduleId") Integer teamScheduleId);

    /** 일정 수정(제목·시간·장소·종류·반복 규칙). 팀 ID는 바꾸지 않는다. 변경된 행 수를 반환 */
    int update(ScheduleDTO schedule);

    /** 일정 삭제. 삭제된 행 수를 반환 */
    int delete(@Param("teamScheduleId") Integer teamScheduleId);
}