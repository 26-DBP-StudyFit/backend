package com.DBP.StudyFit.manager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.BalanceCriterion;
import com.DBP.StudyFit.domain.BalanceItem;
import com.DBP.StudyFit.domain.MatchCriterion;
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
    private static final int MIN_RESPONSES = 2;
    private static final BigDecimal BALANCED_SCORE = BigDecimal.valueOf(70);

    private final TeamManager teamManager;
    private final JoinApplicationManager applications;
    private final StudyProfileManager profiles;

    public TeamBalanceManager(TeamManager teamManager, JoinApplicationManager applications,
                              StudyProfileManager profiles) {
        this.teamManager = teamManager;
        this.applications = applications;
        this.profiles = profiles;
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

        TeamBalanceSnapshots snapshots = readSnapshots(teamId, data.members(), candidate);
        Map<Question, SurveyDistribution> distributions = new EnumMap<>(Question.class);
        for (Question question : Question.values()) {
            SurveyDistribution.Column current = distribution(question, snapshots.current());
            SurveyDistribution.Column after = snapshots.after() == null
                    ? null : distribution(question, snapshots.after());
            distributions.put(question, new SurveyDistribution(question.label, current, after));
        }

        List<BalanceItem> items = calculateBalanceItems(distributions);
        BigDecimal currentScore = overallScore(items, BalanceItem::getCurrent);
        BigDecimal balanceScore = candidate == null
                ? currentScore : overallScore(items, BalanceItem::getAfter);

        return new TeamBalanceResult(data.team(), candidate, data.members().size(),
                currentScore, balanceScore, items, List.copyOf(distributions.values()),
                LocalDateTime.now());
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

    private TeamBalanceSnapshots readSnapshots(
            int teamId, List<TeamMember> members, ApplicationListDTO candidate) throws SQLException {
        try (Connection connection = new JDBCUtil().getConnection()) {
            List<StudyProfile> memberProfiles = readMemberProfiles(connection, members);
            TeamProfileSnapshot current =
                    TeamProfileSnapshot.fromProfiles(teamId, members.size(), memberProfiles);
            if (candidate == null) {
                return new TeamBalanceSnapshots(current, null);
            }

            StudyProfile candidateProfile = profiles.findProfile(connection, candidate.getUserId());
            if (candidateProfile != null) {
                memberProfiles.add(candidateProfile);
            }
            TeamProfileSnapshot after =
                    TeamProfileSnapshot.fromProfiles(teamId, members.size() + 1, memberProfiles);
            return new TeamBalanceSnapshots(current, after);
        }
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

    private List<BalanceItem> calculateBalanceItems(Map<Question, SurveyDistribution> distributions) {
        return List.of(
                item(BalanceCriterion.STUDY_STYLE_DIVERSITY, distributions,
                        Question.STUDY_TIME, Question.STUDY_METHOD),
                item(BalanceCriterion.PLANNING_STYLE_BALANCE, distributions,
                        Question.PLANNING_STYLE),
                item(BalanceCriterion.COMMUNICATION_STYLE_BALANCE, distributions,
                        Question.COMMUNICATION_STYLE),
                item(BalanceCriterion.ACTIVITY_LEVEL_BALANCE, distributions,
                        Question.STUDY_INTENSITY));
    }

    private BalanceItem item(BalanceCriterion criterion,
                             Map<Question, SurveyDistribution> distributions,
                             Question... questions) {
        List<BigDecimal> currentScores = new ArrayList<>();
        List<BigDecimal> afterScores = new ArrayList<>();
        for (Question question : questions) {
            SurveyDistribution distribution = distributions.get(question);
            currentScores.add(questionScore(distribution.getCurrent()));
            afterScores.add(questionScore(distribution.getAfter()));
        }

        boolean hasCandidate = distributions.get(questions[0]).getAfter() != null;
        BalanceItem.Score current = judgment(mean(currentScores));
        BalanceItem.Score after = hasCandidate ? judgment(mean(afterScores)) : null;
        return new BalanceItem(criterion, current, after);
    }

    private BigDecimal questionScore(SurveyDistribution.Column distribution) {
        if (distribution == null) {
            return null;
        }

        List<SurveyDistribution.Count> counts = distribution.getCounts();
        long valid = counts.stream().mapToLong(SurveyDistribution.Count::getCount).sum();
        if (valid < MIN_RESPONSES) {
            return null;
        }

        // 균등 분포에서 가장 멀리 쏠린 경우의 거리를 기준으로 0~100점을 산정한다.
        int choices = counts.size();
        long distance = counts.stream()
                .mapToLong(option -> Math.abs((long) choices * option.getCount() - valid))
                .sum();
        long maxDistance = 2L * (choices - 1) * valid;

        return BigDecimal.valueOf(maxDistance - distance).movePointRight(2)
                .divide(BigDecimal.valueOf(maxDistance), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal overallScore(List<BalanceItem> items,
                                    Function<BalanceItem, BalanceItem.Score> column) {
        List<BigDecimal> scores = new ArrayList<>();
        for (BalanceItem item : items) {
            scores.add(column.apply(item).getValue());
        }
        return mean(scores);
    }

    private BigDecimal mean(List<BigDecimal> scores) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (BigDecimal score : scores) {
            if (score != null) {
                sum = sum.add(score);
                count++;
            }
        }
        return count == 0 ? null
                : sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private BalanceItem.Score judgment(BigDecimal score) {
        if (score == null) {
            return new BalanceItem.Score(null, "판정 보류");
        }
        String label = score.compareTo(BALANCED_SCORE) >= 0 ? "균형" : "쏠림";
        return new BalanceItem.Score(score, label);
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

    private record TeamBalanceSnapshots(TeamProfileSnapshot current, TeamProfileSnapshot after) {
    }

    private record Choice(String code, String label) {
    }

    private enum Question {
        STUDY_TIME("선호 학습 시간", MatchCriterion.STUDY_TIME,
                new Choice(StudyType.MORNING, "아침형"), new Choice(StudyType.NIGHT, "밤형")),
        STUDY_METHOD("학습 방식", MatchCriterion.STUDY_METHOD,
                new Choice(StudyType.TOGETHER, "함께"), new Choice(StudyType.ALONE, "독립")),
        PLANNING_STYLE("계획 성향", MatchCriterion.PLANNING_STYLE,
                new Choice(StudyType.PLANNED, "계획형"), new Choice(StudyType.FLEXIBLE, "유연형")),
        COMMUNICATION_STYLE("소통 빈도", MatchCriterion.COMMUNICATION_STYLE,
                new Choice("H", "자주"), new Choice("M", "보통"), new Choice("L", "가끔")),
        STUDY_INTENSITY("학습 강도", MatchCriterion.STUDY_INTENSITY,
                new Choice("H", "높음"), new Choice("M", "보통"), new Choice("L", "낮음")),
        ACTIVITY_MODE("대면·비대면 선호", MatchCriterion.ACTIVITY_MODE,
                new Choice("O", "대면"), new Choice("X", "비대면"));

        private final String label;
        private final MatchCriterion criterion;
        private final List<Choice> choices;

        Question(String label, MatchCriterion criterion, Choice... choices) {
            this.label = label;
            this.criterion = criterion;
            this.choices = List.of(choices);
        }
    }
}
