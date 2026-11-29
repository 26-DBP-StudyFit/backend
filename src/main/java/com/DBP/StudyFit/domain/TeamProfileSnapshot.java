package com.DBP.StudyFit.domain;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record TeamProfileSnapshot(
        int teamId,
        int memberCount,
        int profiledMemberCount,
        Map<MatchCriterion, Map<String, Integer>> responseCounts) {

    public TeamProfileSnapshot {
        Map<MatchCriterion, Map<String, Integer>> copy = new EnumMap<>(MatchCriterion.class);
        responseCounts.forEach((criterion, counts) -> copy.put(criterion, Map.copyOf(counts)));
        responseCounts = Map.copyOf(copy);
    }

    public static TeamProfileSnapshot fromProfiles(
            int teamId, int memberCount, List<StudyProfile> profiles) {
        Map<MatchCriterion, Map<String, Integer>> distributions = new EnumMap<>(MatchCriterion.class);

        for (MatchCriterion criterion : MatchCriterion.values()) {
            Map<String, Integer> counts = new HashMap<>();
            for (StudyProfile profile : profiles) {
                String answer = criterion.answerOf(profile);
                if (answer != null) {
                    counts.merge(answer, 1, Integer::sum);
                }
            }
            distributions.put(criterion, counts);
        }

        return new TeamProfileSnapshot(teamId, memberCount, profiles.size(), distributions);
    }

    public Map<String, Integer> responsesFor(MatchCriterion criterion) {
        return responseCounts.getOrDefault(criterion, Map.of());
    }
}
