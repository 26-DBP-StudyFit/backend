package com.DBP.StudyFit.domain;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public enum MatchCriterion {
    STUDY_TIME(StudyProfile::getStudyTime, false, StudyType.MORNING, StudyType.NIGHT),
    STUDY_METHOD(StudyProfile::getStudyMethod, false, StudyType.TOGETHER, StudyType.ALONE),
    PLANNING_STYLE(StudyProfile::getPlanningStyle, false, StudyType.PLANNED, StudyType.FLEXIBLE),
    COMMUNICATION_STYLE(StudyProfile::getCommunicationStyle, true, "L", "M", "H"),
    STUDY_INTENSITY(StudyProfile::getStudyIntensity, true, "L", "M", "H"),
    ACTIVITY_MODE(StudyProfile::getActivityMode, false, "O", "X");

    private final Function<StudyProfile, String> readAnswer;
    private final boolean ordered;
    private final List<String> codes;

    MatchCriterion(Function<StudyProfile, String> readAnswer, boolean ordered, String... codes) {
        this.readAnswer = readAnswer;
        this.ordered = ordered;
        this.codes = List.of(codes);
    }

    public String answerOf(StudyProfile profile) {
        String answer = profile == null ? null : readAnswer.apply(profile);
        if (answer == null) {
            return null;
        }

        String code = answer.trim().toUpperCase(Locale.ROOT);
        return codes.contains(code) ? code : null;
    }

    public int pointsFor(String memberValue, String teamValue) {
        int memberIndex = codes.indexOf(memberValue);
        int teamIndex = codes.indexOf(teamValue);
        if (memberIndex < 0 || teamIndex < 0) {
            throw new IllegalArgumentException("비교할 수 없는 설문 응답 코드입니다.");
        }
        if (ordered) {
            return 100 - 50 * Math.abs(memberIndex - teamIndex);
        }
        return memberIndex == teamIndex ? 100 : 0;
    }
}
