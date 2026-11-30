package com.DBP.StudyFit.domain;

import java.util.List;

import lombok.Value;

@Value
public class SurveyDistribution {
    String label;
    Column current;
    Column after;

    public String getChangeDescription() {
        if (after == null || current.getCounts().size() != 2) {
            return null;
        }

        Count first = current.getCounts().get(0);
        Count second = current.getCounts().get(1);
        int beforeGap = Math.abs(first.getCount() - second.getCount());
        int afterGap = Math.abs(after.getCounts().get(0).getCount()
                - after.getCounts().get(1).getCount());
        if (beforeGap == afterGap) {
            return null;
        }

        String change = afterGap < beforeGap ? "줄었습니다." : "늘었습니다.";
        return first.getLabel() + " / " + second.getLabel() + " 인원 차이가 "
                + beforeGap + "명에서 " + afterGap + "명으로 " + change;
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
