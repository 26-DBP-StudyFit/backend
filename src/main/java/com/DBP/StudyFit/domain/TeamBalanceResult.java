package com.DBP.StudyFit.domain;

import java.time.LocalDateTime;
import java.util.List;

import com.DBP.StudyFit.dto.ApplicationListDTO;
import lombok.Value;

@Value
public class TeamBalanceResult {
    Team team;
    ApplicationListDTO candidate;
    int memberCount;
    Integer candidateFitPercent;
    List<SurveyDistribution> distributions;
    LocalDateTime calculatedAt;
}
