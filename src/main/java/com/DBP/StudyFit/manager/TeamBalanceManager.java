package com.DBP.StudyFit.manager;

import java.math.RoundingMode;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.MatchCriterion;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.StudyType;
import com.DBP.StudyFit.domain.SurveyDistribution;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamBalanceResult;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamProfileSnapshot;
import com.DBP.StudyFit.dto.ApplicationListDTO;
import com.DBP.StudyFit.exception.NotTeamLeaderException;
import com.DBP.StudyFit.exception.NotTeamMemberException;

@Service
public class TeamBalanceManager {
    private final TeamManager teamManager;
    private final JoinApplicationManager applications;
    private final StudyProfileManager profiles;
    private final MatchingManager matching;
    private final ActivityManager activity;

    public TeamBalanceManager(TeamManager teamManager, JoinApplicationManager applications,
                              StudyProfileManager profiles, MatchingManager matching, ActivityManager activity) {
        this.teamManager = teamManager;
        this.applications = applications;
        this.profiles = profiles;
        this.matching = matching;
        this.activity = activity;
    }

    public FormData getTeamBalanceFormData(int teamId, int leaderId) throws SQLException {
        TeamData data = loadTeam(teamId, leaderId);
        List<ApplicationListDTO> candidates = findCandidates(teamId, leaderId, data.members());
        Map<Integer, StudyType> memberTypes = new HashMap<>();
        try (Connection connection = new JDBCUtil().getConnection()) {
            for (StudyProfile profile : readMemberProfiles(connection, data.members())) {
                if (profile.getStudyType() != null) {
                    memberTypes.put(profile.getUserId(), profile.getStudyType());
                }
            }
        }
        return new FormData(data.team(), data.members(), candidates, Map.copyOf(memberTypes));
    }

    public TeamBalanceResult analyzeBalance(int teamId, int leaderId, Integer candidateId)
            throws SQLException {
        TeamData data = loadTeam(teamId, leaderId);
        ApplicationListDTO candidate = null;
        if (candidateId != null) {
            candidate = findCandidates(teamId, leaderId, data.members()).stream()
                    .filter(application -> application.getUserId() == candidateId)
                    .findFirst()
                    .orElseThrow(CandidateUnavailableException::new);
        }

        List<StudyProfile> memberProfiles;
        StudyProfile candidateProfile;
        try (Connection connection = new JDBCUtil().getConnection()) {
            memberProfiles = readMemberProfiles(connection, data.members());
            candidateProfile = candidate == null ? null : profiles.findProfile(connection, candidate.getUserId());
        }

        int memberCount = data.members().size();
        TeamProfileSnapshot current = TeamProfileSnapshot.fromProfiles(teamId, memberCount, memberProfiles);
        TeamProfileSnapshot after = null;
        Integer candidateFitPercent = null;
        if (candidate != null) {
            MatchResult match = matching.evaluate(candidateProfile, data.team(), current,
                    activity.calculateOverallActivityMetrics(candidate.getUserId())).getMatchResult();
            if (match.getTotalScore() != null) {
                candidateFitPercent = match.getTotalScore().setScale(0, RoundingMode.HALF_UP).intValueExact();
            }

            if (candidateProfile != null) {
                memberProfiles.add(candidateProfile);
            }
            after = TeamProfileSnapshot.fromProfiles(teamId, memberCount + 1, memberProfiles);
        }

        List<SurveyDistribution> distributions = new ArrayList<>();
        for (Question question : Question.values()) {
            SurveyDistribution.Column currentColumn = distribution(question, current);
            SurveyDistribution.Column afterColumn = after == null ? null : distribution(question, after);
            String explanation = candidate == null ? null : question.explainCandidate(
                    candidateProfile, current.responsesFor(question.criterion), data.team().getRegionCode());
            distributions.add(new SurveyDistribution(question.label, currentColumn, afterColumn, explanation));
        }
        return new TeamBalanceResult(data.team(), candidate, memberCount, candidateFitPercent,
                List.copyOf(distributions), LocalDateTime.now());
    }

    private TeamData loadTeam(int teamId, int leaderId) throws SQLException {
        requireLeader(teamId, leaderId);
        Team team = teamManager.findTeam(teamId);
        if (team == null) {
            throw new SQLException("분석 대상 팀을 조회할 수 없습니다.");
        }
        return new TeamData(team, teamManager.findMembers(teamId));
    }

    private void requireLeader(int teamId, int userId) {
        try {
            teamManager.validateLeader(teamId, userId);
        } catch (NotTeamMemberException | SecurityException exception) {
            throw new NotTeamLeaderException("해당 팀의 팀장만 균형을 분석할 수 있습니다.");
        }
    }

    private List<ApplicationListDTO> findCandidates(int teamId, int leaderId,
                                                    List<TeamMember> members) {
        Set<Integer> memberIds = members.stream().map(TeamMember::getMemberId)
                .collect(Collectors.toSet());
        Map<Integer, ApplicationListDTO> byApplicant = new LinkedHashMap<>();
        for (ApplicationListDTO application : applications.getPendingApplications(teamId, leaderId)) {
            int applicantId = application.getUserId();
            if (!memberIds.contains(applicantId)) {
                byApplicant.merge(applicantId, application, (first, second) ->
                        first.getApplicationId() >= second.getApplicationId() ? first : second);
            }
        }
        return List.copyOf(byApplicant.values());
    }

    private List<StudyProfile> readMemberProfiles(Connection connection, List<TeamMember> members)
            throws SQLException {
        List<StudyProfile> memberProfiles = new ArrayList<>();
        for (TeamMember member : members) {
            StudyProfile profile = profiles.findProfile(connection, member.getMemberId());
            if (profile != null) {
                memberProfiles.add(profile);
            }
        }
        return memberProfiles;
    }

    private SurveyDistribution.Column distribution(Question question, TeamProfileSnapshot snapshot) {
        Map<String, Integer> responses = snapshot.responsesFor(question.criterion);
        List<SurveyDistribution.Count> counts = question.choices.stream()
                .map(choice -> new SurveyDistribution.Count(
                        choice.label(), responses.getOrDefault(choice.code(), 0)))
                .toList();
        int valid = counts.stream().mapToInt(SurveyDistribution.Count::getCount).sum();
        return new SurveyDistribution.Column(counts, snapshot.getMemberCount() - valid);
    }

    public record FormData(Team team, List<TeamMember> members,
                           List<ApplicationListDTO> candidates, Map<Integer, StudyType> memberTypes) {
    }

    public static class CandidateUnavailableException extends RuntimeException {
        public CandidateUnavailableException() {
            super("이 팀에서 분석할 수 있는 대기 중인 가입 신청자를 선택해 주세요.");
        }
    }

    private record TeamData(Team team, List<TeamMember> members) {
    }

    private record Choice(String code, String label, String suggestion) {
    }

    private enum Question {
        STUDY_TIME("선호 학습 시간", MatchCriterion.STUDY_TIME,
                "정기 모임에 참석할 수 있는 시간대를 합류 전에 맞춰 보세요.",
                new Choice(StudyType.MORNING, "아침형", "오전 모임에 참여하거나 아침에 진행한 내용을 공유하는 방식이 잘 맞을 수 있어요."),
                new Choice(StudyType.NIGHT, "밤형", "저녁 모임에 참여하거나 늦은 시간에 풀이를 정리해 공유하는 방식이 잘 맞을 수 있어요.")),
        STUDY_METHOD("학습 방식", MatchCriterion.STUDY_METHOD,
                "첫 모임에서 함께 문제를 풀 시간과 각자 공부할 시간을 나눠 보세요.",
                new Choice(StudyType.TOGETHER, "함께", "모임에서 함께 문제를 풀고 서로의 풀이를 확인하는 방식에 자연스럽게 참여할 수 있어요."),
                new Choice(StudyType.ALONE, "독립", "각자 맡은 분량을 공부하고 모임에서 풀이를 공유하는 방식이라면 자연스럽게 참여할 수 있어요.")),
        PLANNING_STYLE("계획 성향", MatchCriterion.PLANNING_STYLE,
                "꼭 지킬 마감과 상황에 따라 바꿀 수 있는 일정을 미리 정해 보세요.",
                new Choice(StudyType.PLANNED, "계획형", "주간 계획과 마감일을 공유하고 그에 맞춰 진행하는 방식이 잘 맞을 수 있어요."),
                new Choice(StudyType.FLEXIBLE, "유연형", "공통 목표를 정해 두고 진행 상황에 따라 세부 일정을 조정하는 방식이 잘 맞을 수 있어요.")),
        COMMUNICATION_STYLE("소통 빈도", MatchCriterion.COMMUNICATION_STYLE,
                "정기 공유 시간과 급한 연락 기준을 먼저 정해 보세요.",
                new Choice("H", "자주", "막힌 문제나 진행 상황을 수시로 공유하는 방식이 잘 맞을 수 있어요."),
                new Choice("M", "보통", "정기적으로 진행 상황을 공유하고 필요할 때 추가로 연락하는 방식이 잘 맞을 수 있어요."),
                new Choice("L", "가끔", "평소에는 공부에 집중하고 필요한 내용은 모아서 공유하는 방식이 잘 맞을 수 있어요.")),
        STUDY_INTENSITY("학습 강도", MatchCriterion.STUDY_INTENSITY,
                "첫 주에 함께 할 필수 분량과 추가로 할 선택 과제를 나눠 보세요.",
                new Choice("H", "높음", "목표 분량을 정해 집중적으로 진행하는 모임에 맞춰 참여하기 수월할 수 있어요."),
                new Choice("M", "보통", "꾸준히 진행하면서 여유가 있을 때 추가 과제를 하는 방식이 잘 맞을 수 있어요."),
                new Choice("L", "낮음", "부담 없는 기본 분량을 정하고 꾸준히 이어가는 방식이 잘 맞을 수 있어요.")),
        ACTIVITY_MODE("대면·비대면 선호", MatchCriterion.ACTIVITY_MODE,
                "모임 장소와 온라인 참여 가능 여부를 합류 전에 정해 보세요.",
                new Choice("O", "대면", "같은 공간에서 질문이나 풀이를 바로 주고받는 모임 방식이 잘 맞을 수 있어요."),
                new Choice("X", "비대면", "화상 모임과 공유 문서로 진행하는 방식이 잘 맞을 수 있어요."));

        private final String label;
        private final MatchCriterion criterion;
        private final String discussion;
        private final List<Choice> choices;

        Question(String label, MatchCriterion criterion, String discussion, Choice... choices) {
            this.label = label;
            this.criterion = criterion;
            this.discussion = discussion;
            this.choices = List.of(choices);
        }

        String explainCandidate(StudyProfile profile, Map<String, Integer> teamAnswers, RegionCode region) {
            String answer = criterion.answerOf(profile);
            if (answer == null) {
                return "후보의 설문 응답이 없어 이 항목을 비교하기 어려워요. " + discussion;
            }

            Choice choice = choices.stream().filter(option -> option.code().equals(answer))
                    .findFirst().orElseThrow();
            String introduction = "후보의 선호는 ‘" + choice.label() + "’입니다. ";
            if (this == ACTIVITY_MODE && region == RegionCode.ONLINE) {
                if ("X".equals(answer)) {
                    return introduction + "팀의 비대면 모집 조건과 같아요. " + choice.suggestion();
                }
                return introduction + "팀은 비대면으로 모집하고 있어요. 화상 모임으로도 꾸준히 참여할 수 있는지 확인해 보세요.";
            }

            int total = teamAnswers.values().stream().mapToInt(Integer::intValue).sum();
            if (total == 0) {
                return introduction + "현재 팀의 응답이 없어 이 항목을 비교하기 어려워요. " + discussion;
            }

            for (Choice teamChoice : choices) {
                if (teamAnswers.getOrDefault(teamChoice.code(), 0) > total / 2) {
                    if (teamChoice.equals(choice)) {
                        return introduction + "팀에서 가장 많이 고른 응답과 같아요. " + choice.suggestion();
                    }
                    return introduction + "팀은 ‘" + teamChoice.label() + "’ 응답이 더 많아 이 부분의 선호가 조금 달라요. "
                            + discussion;
                }
            }

            return introduction + "팀 안에서도 이 항목의 선호가 나뉘어요. " + discussion;
        }
    }
}
