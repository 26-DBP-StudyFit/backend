package com.DBP.StudyFit.domain;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

public final class ProfileComparison {
    private final MatchCriterion criterion;
    private final String memberValue;
    private final Map<String, Integer> teamValues;
    private final Source source;
    private final BigDecimal score;

    public enum Source {
        TEAM_PROFILES,
        TEAM_RECRUITMENT
    }

    public ProfileComparison(MatchCriterion criterion, String memberValue,
                             Map<String, Integer> teamValues, Source source, BigDecimal score) {
        this.criterion = criterion;
        this.memberValue = memberValue;
        this.teamValues = Map.copyOf(teamValues);
        this.source = source;
        this.score = score;
    }

    public MatchCriterion getCriterion() {
        return criterion;
    }

    public String getMemberValue() {
        return memberValue;
    }

    public Map<String, Integer> getTeamValues() {
        return teamValues;
    }

    public Source getSource() {
        return source;
    }

    public BigDecimal getScore() {
        return score;
    }

    public String getDescription() {
        if (memberValue == null && teamValues.isEmpty()) {
            return "회원과 팀에 모두 비교 가능한 응답이 없습니다.";
        }
        if (memberValue == null) {
            return "회원의 해당 항목에 유효한 응답이 없습니다.";
        }
        if (teamValues.isEmpty()) {
            return "팀원의 해당 항목에 유효한 응답이 없습니다.";
        }
        String candidate = "후보 " + criterion.labelOf(memberValue);
        if (source == Source.TEAM_RECRUITMENT) {
            return candidate + " · 팀 모집 조건 비대면";
        }

        String distribution = teamValues.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(answer -> criterion.labelOf(answer.getKey()) + " " + answer.getValue() + "명")
                .collect(Collectors.joining(" / "));
        return candidate + " · 팀은 " + distribution;
    }
}
