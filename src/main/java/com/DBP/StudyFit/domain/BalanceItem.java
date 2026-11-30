package com.DBP.StudyFit.domain;

import java.math.BigDecimal;

import lombok.Value;

@Value
public class BalanceItem {
    BalanceCriterion criterion;
    Score current;
    Score after;

    @Value
    public static class Score {
        BigDecimal value;
        String judgment;
    }
}
