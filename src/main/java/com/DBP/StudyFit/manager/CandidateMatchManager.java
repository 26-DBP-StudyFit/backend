package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.JoinApplication;
import com.DBP.StudyFit.domain.JoinApplicationStatus;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.ProfileComparison;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.ReceivedApplicationDetailDto;
import com.DBP.StudyFit.dto.MatchEvaluation;
import com.DBP.StudyFit.exception.UserNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CandidateMatchManager {
    private final JoinApplicationManager joinApplicationManager;
    private final TeamManager teamManager;
    private final UserManager userManager;
    private final StudyProfileManager studyProfileManager;
    private final MatchingManager matchingManager;
    private final ActivityManager activityManager;

    public CandidateMatchManager(
            JoinApplicationManager joinApplicationManager,
            TeamManager teamManager,
            UserManager userManager,
            StudyProfileManager studyProfileManager,
            MatchingManager matchingManager,
            ActivityManager activityManager) {
        this.joinApplicationManager = joinApplicationManager;
        this.teamManager = teamManager;
        this.userManager = userManager;
        this.studyProfileManager = studyProfileManager;
        this.matchingManager = matchingManager;
        this.activityManager = activityManager;
    }

    public Optional<MatchPage> evaluateCandidate(int teamId, int candidateId, int leaderId) {
        return joinApplicationManager.getPendingCandidateApplication(teamId, candidateId, leaderId)
                .map(this::describe)
                .filter(page -> page.application().isMatchAvailable());
    }

    /** B파트에서 팀장 권한과 대상 신청을 확인한 뒤 호출한다. */
    public ReceivedApplicationDetailDto describeApplication(JoinApplication authorizedApplication) {
        return describe(authorizedApplication).application();
    }

    private MatchPage describe(JoinApplication application) {
        Team team = teamManager.findTeam(application.getTeamId());
        User candidate = findCandidate(application.getUserId());
        StudyProfile profile = candidate == null
                ? null
                : studyProfileManager.findProfile(candidate.getUserId());

        boolean matchAvailable = application.getStatus() == JoinApplicationStatus.PENDING
                && team != null && candidate != null;
        MatchResult matchResult = null;
        Map<String, String> reasons = Map.of();
        Integer matchPercent = null;

        ActivityMetrics activityMetrics = null;
        if (matchAvailable) {
            activityMetrics = activityManager.calculateOverallActivityMetrics(candidate.getUserId());
            MatchEvaluation evaluation = matchingManager.calculateMatch(
                    candidate.getUserId(), team, activityMetrics);
            matchResult = evaluation.getMatchResult();
            reasons = evaluation.getComparisons().stream()
                    .filter(comparison -> comparison.getScore() != null)
                    .collect(Collectors.toMap(
                            comparison -> comparison.getCriterion().name(),
                            ProfileComparison::getDescription));

            BigDecimal totalScore = matchResult.getTotalScore();
            if (totalScore != null) {
                matchPercent = totalScore.setScale(0, RoundingMode.HALF_UP).intValueExact();
            }
        }

        ReceivedApplicationDetailDto detail = new ReceivedApplicationDetailDto(
                application.getApplicationId(),
                application.getTeamId(),
                team == null ? null : team.getTitle(),
                application.getUserId(),
                candidate == null ? "조회할 수 없는 회원" : candidate.getName(),
                candidate == null ? null : candidate.getTemperature(),
                application.getCreatedAt(),
                application.getStatus(),
                profile,
                matchAvailable,
                matchPercent);

        return new MatchPage(detail, team, matchResult, reasons, activityMetrics);
    }

    private User findCandidate(int candidateId) {
        try {
            return userManager.findUser(candidateId);
        } catch (UserNotFoundException e) {
            return null;
        }
    }

    public record MatchPage(
            ReceivedApplicationDetailDto application,
            Team team,
            MatchResult matchResult,
            Map<String, String> criterionReasons,
            ActivityMetrics activityMetrics
    ) { }
}
