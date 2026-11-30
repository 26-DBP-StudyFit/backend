package com.DBP.StudyFit.manager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchCriterion;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.ProfileComparison;
import com.DBP.StudyFit.domain.ProfileComparison.Source;
import com.DBP.StudyFit.domain.RegionCode;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.TeamMember;
import com.DBP.StudyFit.domain.TeamProfileSnapshot;
import com.DBP.StudyFit.dto.MatchEvaluation;
import org.springframework.stereotype.Service;

@Service
public class MatchingManager {
    private static final int SCORE_SCALE = 2;
    private static final RoundingMode SCORE_ROUNDING = RoundingMode.HALF_UP;
    private static final String ACTIVITY_HISTORY = "ACTIVITY_HISTORY";
    private static final int ACTIVITY_HISTORY_WEIGHT = 10;

    private static final Map<MatchCriterion, Integer> WEIGHTS = Map.of(
            MatchCriterion.STUDY_TIME, 20,
            MatchCriterion.STUDY_METHOD, 20,
            MatchCriterion.PLANNING_STYLE, 15,
            MatchCriterion.COMMUNICATION_STYLE, 15,
            MatchCriterion.STUDY_INTENSITY, 15,
            MatchCriterion.ACTIVITY_MODE, 15);

    private final StudyProfileManager studyProfileManager;
    private final TeamManager teamManager;

    public MatchingManager(StudyProfileManager studyProfileManager, TeamManager teamManager) {
        this.studyProfileManager = studyProfileManager;
        this.teamManager = teamManager;
    }

    public MatchEvaluation calculateMatch(int userId, int teamId) {
        Team team = teamManager.findTeam(teamId);
        if (team == null) {
            throw new IllegalStateException("팀이 없거나 팀 정보를 조회하지 못했습니다.");
        }
        return calculateMatch(userId, team);
    }

    public MatchEvaluation calculateMatch(int userId, Team team) {
        return calculateMatch(userId, team, null);
    }

    public MatchEvaluation calculateMatch(
            int userId, Team team, ActivityMetrics activityMetrics) {
        StudyProfile profile = studyProfileManager.findProfile(userId);
        return evaluate(profile, team, createSnapshot(team.getTeamId(), userId),
                activityMetrics);
    }

    MatchEvaluation calculateMatch(Connection connection, StudyProfile profile, Team team)
            throws SQLException {
        return calculateMatch(connection, profile, team, null);
    }

    MatchEvaluation calculateMatch(Connection connection, StudyProfile profile, Team team,
                                   ActivityMetrics activityMetrics)
            throws SQLException {
        int teamId = team.getTeamId();
        List<Integer> memberIds = otherMemberIds(
                teamManager.findMembers(connection, teamId), profile.getUserId());
        List<StudyProfile> profiles = new ArrayList<>();
        for (int memberId : memberIds) {
            StudyProfile memberProfile = studyProfileManager.findProfile(connection, memberId);
            if (memberProfile != null) {
                profiles.add(memberProfile);
            }
        }
        TeamProfileSnapshot snapshot = TeamProfileSnapshot.fromProfiles(
                teamId, memberIds.size(), profiles);
        return evaluate(profile, team, snapshot, activityMetrics);
    }

    private MatchEvaluation evaluate(StudyProfile profile, Team team, TeamProfileSnapshot snapshot,
                                     ActivityMetrics activityMetrics) {
        int teamId = team.getTeamId();
        List<ProfileComparison> comparisons = new ArrayList<>();
        List<CriterionScore> criterionScores = new ArrayList<>();
        BigDecimal weightedSum = BigDecimal.ZERO;
        long comparedWeight = 0;

        for (MatchCriterion criterion : MatchCriterion.values()) {
            ProfileComparison comparison = compareProfile(criterion, profile, team, snapshot);
            comparisons.add(comparison);
            BigDecimal score = comparison.getScore();
            if (score != null) {
                int weight = WEIGHTS.get(criterion);
                criterionScores.add(new CriterionScore(criterion.name(), 0, teamId, score));
                weightedSum = weightedSum.add(score.multiply(BigDecimal.valueOf(weight)));
                comparedWeight += weight;
            }
        }

        if (activityMetrics != null && activityMetrics.getActivityScore() != null) {
            BigDecimal score = BigDecimal.valueOf(activityMetrics.getActivityScore())
                    .setScale(SCORE_SCALE, SCORE_ROUNDING);
            criterionScores.add(new CriterionScore(ACTIVITY_HISTORY, 0, teamId, score));
            weightedSum = weightedSum.add(score.multiply(BigDecimal.valueOf(ACTIVITY_HISTORY_WEIGHT)));
            comparedWeight += ACTIVITY_HISTORY_WEIGHT;
        }

        MatchResult matchResult = new MatchResult();
        matchResult.setTeamId(teamId);
        matchResult.setCriterionScores(criterionScores);
        if (comparedWeight > 0) {
            matchResult.setTotalScore(divideScore(weightedSum, comparedWeight));
        }
        return new MatchEvaluation(matchResult, snapshot, comparisons);
    }

    private TeamProfileSnapshot createSnapshot(int teamId, int userId) {
        List<Integer> memberIds = otherMemberIds(teamManager.findMembers(teamId), userId);

        List<StudyProfile> profiles = memberIds.stream()
                .map(studyProfileManager::findProfile)
                .filter(Objects::nonNull)
                .toList();

        return TeamProfileSnapshot.fromProfiles(teamId, memberIds.size(), profiles);
    }

    private List<Integer> otherMemberIds(List<TeamMember> members, int userId) {
        return members.stream()
                .map(TeamMember::getMemberId)
                .filter(memberId -> memberId != userId)
                .distinct()
                .toList();
    }

    private ProfileComparison compareProfile(
            MatchCriterion criterion, StudyProfile profile, Team team, TeamProfileSnapshot snapshot) {
        String memberValue = criterion.answerOf(profile);
        Map<String, Integer> teamValues = snapshot.responsesFor(criterion);
        Source source = Source.TEAM_PROFILES;

        if (criterion == MatchCriterion.ACTIVITY_MODE && team.getRegionCode() == RegionCode.ONLINE) {
            teamValues = Map.of("X", 1);
            source = Source.TEAM_RECRUITMENT;
        }

        BigDecimal score = null;
        if (memberValue != null && !teamValues.isEmpty()) {
            long pointSum = 0;
            int answerCount = 0;
            for (Map.Entry<String, Integer> response : teamValues.entrySet()) {
                int count = response.getValue();
                pointSum += (long) criterion.pointsFor(memberValue, response.getKey()) * count;
                answerCount += count;
            }
            score = divideScore(BigDecimal.valueOf(pointSum), answerCount);
        }

        return new ProfileComparison(criterion, memberValue, teamValues, source, score);
    }

    private static BigDecimal divideScore(BigDecimal numerator, long denominator) {
        return numerator.divide(BigDecimal.valueOf(denominator), SCORE_SCALE, SCORE_ROUNDING);
    }
}
