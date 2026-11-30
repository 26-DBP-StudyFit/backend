package com.DBP.StudyFit.dto;

import java.util.List;

import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.ProfileComparison;
import com.DBP.StudyFit.domain.TeamProfileSnapshot;

public final class MatchEvaluation {
    private final MatchResult matchResult;
    private final TeamProfileSnapshot teamSnapshot;
    private final List<ProfileComparison> comparisons;

    public MatchEvaluation(MatchResult matchResult, TeamProfileSnapshot teamSnapshot,
                           List<ProfileComparison> comparisons) {
        this.matchResult = matchResult;
        this.teamSnapshot = teamSnapshot;
        this.comparisons = List.copyOf(comparisons);
    }

    public MatchResult getMatchResult() {
        return matchResult;
    }

    public TeamProfileSnapshot getTeamSnapshot() {
        return teamSnapshot;
    }

    public List<ProfileComparison> getComparisons() {
        return comparisons;
    }
}
