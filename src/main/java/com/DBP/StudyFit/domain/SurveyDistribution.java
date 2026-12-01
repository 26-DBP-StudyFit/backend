package com.DBP.StudyFit.domain;

import java.util.List;
import java.util.stream.Collectors;

import lombok.Value;

@Value
public class SurveyDistribution {
    String label;
    Column current;
    Column after;
    String candidateExplanation;

    public String getExplanation() {
        if (after != null) {
            return candidateExplanation;
        }

        int highestCount = current.getCounts().stream().mapToInt(Count::getCount).max().orElse(0);
        if (highestCount == 0) {
            return "현재 팀에 이 항목의 유효 응답이 없어요.";
        }

        List<String> mostCommon = current.getCounts().stream()
                .filter(option -> option.getCount() == highestCount)
                .map(Count::getLabel)
                .toList();
        if (mostCommon.size() == 1) {
            return "현재 팀에서 ‘%s’ 응답이 %d명으로 가장 많아요."
                    .formatted(mostCommon.getFirst(), highestCount);
        }
        String labels = mostCommon.stream().map(option -> "‘" + option + "’")
                .collect(Collectors.joining(", "));
        return "%s 응답이 각각 %d명으로 가장 많아요.".formatted(labels, highestCount);
    }

    @Value
    public static class Column {
        List<Count> counts;
        int missing;
    }

    @Value
    public static class Count {
        String label;
        int count;
    }
}
