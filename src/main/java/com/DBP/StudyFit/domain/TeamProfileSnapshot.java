package com.DBP.StudyFit.domain;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TeamProfileSnapshot {
    private final int teamId;
    private final int memberCount;
    private final int profiledMemberCount;
    private final Map<MatchCriterion, Map<String, Integer>> responseCounts;

    public TeamProfileSnapshot(int teamId, int memberCount, int profiledMemberCount,
                               Map<MatchCriterion, Map<String, Integer>> responseCounts) {
        this.teamId = teamId;
        this.memberCount = memberCount;
        this.profiledMemberCount = profiledMemberCount;
        Map<MatchCriterion, Map<String, Integer>> copy = new EnumMap<>(MatchCriterion.class);
        responseCounts.forEach((criterion, counts) -> copy.put(criterion, Map.copyOf(counts)));
        this.responseCounts = Map.copyOf(copy);
    }

    public int getTeamId() {
        return teamId;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public int getProfiledMemberCount() {
        return profiledMemberCount;
    }

    public Map<MatchCriterion, Map<String, Integer>> getResponseCounts() {
        return responseCounts;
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
