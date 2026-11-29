package com.DBP.StudyFit.dto;

import com.DBP.StudyFit.domain.MatchResult;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public final class RecommendationTeamRow {
    private final MatchResult result;
    private final String title;
    private final String category;
    private final String studyDay;
    private final String startTime;
    private final String endTime;
    private final String regionName;
}
