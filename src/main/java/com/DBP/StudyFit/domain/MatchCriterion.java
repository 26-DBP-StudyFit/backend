package com.DBP.StudyFit.domain;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public enum MatchCriterion {
    STUDY_TIME(StudyProfile::getStudyTime, false, List.of("아침형", "밤형"), StudyType.MORNING, StudyType.NIGHT),
    STUDY_METHOD(StudyProfile::getStudyMethod, false, List.of("함께", "독립"), StudyType.TOGETHER, StudyType.ALONE),
    PLANNING_STYLE(StudyProfile::getPlanningStyle, false, List.of("계획형", "유연형"), StudyType.PLANNED, StudyType.FLEXIBLE),
    COMMUNICATION_STYLE(StudyProfile::getCommunicationStyle, true, List.of("가끔", "보통", "자주"), "L", "M", "H"),
    STUDY_INTENSITY(StudyProfile::getStudyIntensity, true, List.of("낮음", "보통", "높음"), "L", "M", "H"),
    ACTIVITY_MODE(StudyProfile::getActivityMode, false, List.of("대면", "비대면"), "O", "X");

    private final Function<StudyProfile, String> readAnswer;
    private final boolean ordered;
    private final List<String> codes;
    private final List<String> labels;

    MatchCriterion(Function<StudyProfile, String> readAnswer, boolean ordered,
                   List<String> labels, String... codes) {
        this.readAnswer = readAnswer;
        this.ordered = ordered;
        this.codes = List.of(codes);
        this.labels = labels;
    }

    String labelOf(String code) {
        return labels.get(codes.indexOf(code));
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
