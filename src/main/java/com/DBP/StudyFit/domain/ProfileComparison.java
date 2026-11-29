package com.DBP.StudyFit.domain;

import java.math.BigDecimal;
import java.util.Map;

public record ProfileComparison(
        MatchCriterion criterion,
        String memberValue,
        Map<String, Integer> teamValues,
        Source source,
        BigDecimal score) {

    public enum Source {
        TEAM_PROFILES,
        TEAM_RECRUITMENT
    }

    public ProfileComparison {
        teamValues = Map.copyOf(teamValues);
    }

    public String description() {
        if (memberValue == null && teamValues.isEmpty()) {
            return "회원과 팀에 모두 비교 가능한 응답이 없습니다.";
        }
        if (memberValue == null) {
            return "회원의 해당 항목에 유효한 응답이 없습니다.";
        }
        if (teamValues.isEmpty()) {
            return "팀원의 해당 항목에 유효한 응답이 없습니다.";
        }
        if (source == Source.TEAM_RECRUITMENT) {
            return "회원의 활동 방식과 팀의 온라인 모집 조건을 비교했습니다.";
        }

        int answerCount = teamValues.values().stream().mapToInt(Integer::intValue).sum();
        return "팀원의 유효 응답 %d건과 비교한 점수의 평균입니다.".formatted(answerCount);
    }
}
