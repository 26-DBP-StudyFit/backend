package com.DBP.StudyFit.dto;

import com.DBP.StudyFit.domain.JoinApplicationStatus;
import com.DBP.StudyFit.domain.StudyProfile;
import lombok.Value;

import java.time.LocalDateTime;

@Value
public class ReceivedApplicationDetailDto {
    int applicationId;
    int teamId;
    String teamTitle;
    int applicantId;
    String applicantName;
    Double applicantTemperature;
    LocalDateTime createdAt;
    JoinApplicationStatus status;
    StudyProfile studyProfile;
    boolean matchAvailable;
    Integer matchPercent;
}
