package com.DBP.StudyFit.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BalanceCriterion {
    STUDY_STYLE_DIVERSITY("학습 스타일 다양성", "선호 학습 시간과 학습 방식"),
    PLANNING_STYLE_BALANCE("계획 성향 균형", "계획 성향"),
    COMMUNICATION_STYLE_BALANCE("소통 방식 균형", "소통 빈도"),
    ACTIVITY_LEVEL_BALANCE("활동 수준 균형", "학습 강도");

    private final String label;
    private final String description;
}
