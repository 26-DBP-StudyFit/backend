package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.dao.CriterionScoreDAO;
import com.DBP.StudyFit.dao.MatchResultDAO;
import com.DBP.StudyFit.dao.RecommendationDAO;
import com.DBP.StudyFit.domain.ActivityMetrics;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.Recommendation;
import com.DBP.StudyFit.domain.StudyProfile;
import com.DBP.StudyFit.domain.StudyType;
import com.DBP.StudyFit.domain.Team;
import com.DBP.StudyFit.dto.RecommendationTeamRow;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class RecommendationManager {
    private static final int DISPLAY_LIMIT = 5;

    private final JDBCUtil jdbc = new JDBCUtil();
    private final RecommendationDAO recommendationDAO;
    private final MatchResultDAO matchResultDAO;
    private final CriterionScoreDAO criterionScoreDAO;
    private final StudyProfileManager studyProfileManager;
    private final TeamManager teamManager;
    private final MatchingManager matchingManager;
    private final ActivityManager activityManager;

    public RecommendationManager(RecommendationDAO recommendationDAO,
                                 MatchResultDAO matchResultDAO,
                                 CriterionScoreDAO criterionScoreDAO,
                                 StudyProfileManager studyProfileManager,
                                 TeamManager teamManager,
                                 MatchingManager matchingManager,
                                 ActivityManager activityManager) {
        this.recommendationDAO = recommendationDAO;
        this.matchResultDAO = matchResultDAO;
        this.criterionScoreDAO = criterionScoreDAO;
        this.studyProfileManager = studyProfileManager;
        this.teamManager = teamManager;
        this.matchingManager = matchingManager;
        this.activityManager = activityManager;
    }

    public Page latestPage(int memberId) throws SQLException {
        try (Connection connection = jdbc.getConnection()) {
            StudyProfile profile = studyProfileManager.findProfile(connection, memberId);
            Recommendation recommendation =
                    recommendationDAO.findLatestByMemberId(connection, memberId).orElse(null);
            List<RecommendationTeamRow> teams = recommendation == null
                    ? List.of()
                    : matchResultDAO.findTop(connection, recommendation.getRecommendationId(),
                            DISPLAY_LIMIT);
            if (recommendation != null) {
                recommendation.setMatchResults(teams.stream()
                        .map(RecommendationTeamRow::getResult)
                        .toList());
            }
            return new Page(completedStudyType(profile), recommendation, teams);
        }
    }

    public Optional<RecommendationTeamRow> getMatchResult(int memberId, int recommendationId,
                                                          int teamId) throws SQLException {
        try (Connection connection = jdbc.getConnection()) {
            return getMatchResult(connection, memberId, recommendationId, teamId);
        }
    }

    Optional<RecommendationTeamRow> getMatchResult(Connection connection, int memberId,
                                                  int recommendationId, int teamId) throws SQLException {
        if (!recommendationDAO.existsByIdAndMemberId(connection, recommendationId, memberId)) {
            return Optional.empty();
        }

        Optional<RecommendationTeamRow> team = matchResultDAO.findById(connection, recommendationId, teamId);
        if (team.isPresent()) {
            team.get().getResult().setCriterionScores(
                    criterionScoreDAO.findByMatchResult(connection, recommendationId, teamId));
        }
        return team;
    }

    public Outcome recommendTeams(int memberId) throws SQLException {
        return recommendTeams(memberId, false);
    }

    public Outcome recommendTeams(int memberId, boolean activityHistoryApplied) throws SQLException {
        StudyProfile profile;
        List<Team> candidates;
        try (Connection connection = jdbc.getConnection()) {
            profile = studyProfileManager.findProfile(connection, memberId);
            if (completedStudyType(profile) == null) {
                return Outcome.SURVEY_REQUIRED;
            }
            candidates = teamManager.findRecommendationCandidates(connection, memberId);
        }

        List<MatchResult> ranked = new ArrayList<>();
        if (!candidates.isEmpty()) {
            ActivityMetrics activityMetrics = activityHistoryApplied
                    ? activityManager.calculateOverallActivityMetrics(memberId)
                    : null;

            try (Connection connection = jdbc.getConnection()) {
                for (Team team : candidates) {
                    MatchResult result = matchingManager.calculateMatch(connection, profile, team, activityMetrics)
                            .getMatchResult();
                    if (result.getTotalScore() != null) {
                        ranked.add(result);
                    }
                }
            }
        }

        ranked.sort(Comparator.comparing(MatchResult::getTotalScore, Comparator.reverseOrder())
                .thenComparingInt(MatchResult::getTeamId));
        for (int index = 0; index < ranked.size(); index++) {
            ranked.get(index).setMatchRank(index + 1);
        }

        try (Connection connection = jdbc.getConnection()) {
            save(connection, memberId, ranked);
        }
        return ranked.isEmpty() ? Outcome.NO_MATCHES : Outcome.SAVED;
    }

    void save(Connection connection, int memberId, List<MatchResult> results) throws SQLException {
        connection.setAutoCommit(false);
        try {
            int recommendationId = recommendationDAO.insert(connection, memberId);
            matchResultDAO.insertAll(connection, recommendationId, results);
            criterionScoreDAO.insertAll(connection, recommendationId, results);
            connection.commit();
        } catch (SQLException | RuntimeException failure) {
            try {
                connection.rollback();
            } catch (SQLException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
    }

    private StudyType completedStudyType(StudyProfile profile) {
        return profile != null && profile.isComplete() ? profile.getStudyType() : null;
    }

    public enum Outcome {
        SAVED,
        SURVEY_REQUIRED,
        NO_MATCHES
    }

    public record Page(StudyType studyType, Recommendation recommendation,
                       List<RecommendationTeamRow> teams) {
    }
}
