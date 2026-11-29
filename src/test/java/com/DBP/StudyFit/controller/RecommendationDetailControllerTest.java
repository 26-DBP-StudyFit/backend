package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.CriterionScore;
import com.DBP.StudyFit.domain.MatchResult;
import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.dto.RecommendationTeamRow;
import com.DBP.StudyFit.manager.RecommendationManager;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.mockito.Mockito.when;

class RecommendationDetailControllerTest {
    private static final String DETAIL_URI = "/recommendations/12/teams/7";

    private final RecommendationManager manager = mock(RecommendationManager.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new RecommendationDetailController(manager)).build();

    @Test
    void publishesStoredValuesAndLabelsUsingTheSessionMember() throws Exception {
        MatchResult result = new MatchResult(12, 7, new BigDecimal("92.35"), 2);
        List<CriterionScore> scores = List.of(
                new CriterionScore("STUDY_TIME", 12, 7, new BigDecimal("90.25")),
                new CriterionScore("OLD_CODE", 12, 7, new BigDecimal("0.00")));
        result.setCriterionScores(scores);
        RecommendationTeamRow team = new RecommendationTeamRow(result, "알고리즘 스터디",
                "MAJOR_STUDY", "MONDAY", "18:00", "20:00", "서울특별시");
        when(manager.getMatchResult(31, 12, 7)).thenReturn(Optional.of(team));

        mvc.perform(get(DETAIL_URI).sessionAttr(UserController.SESSION_USER, user(31)).param("memberId", "32"))
                .andExpect(status().isOk())
                .andExpect(view().name("recommendation/recommendationDetail"))
                .andExpect(model().attribute("matchResult", result))
                .andExpect(model().attribute("criterionScores", scores))
                .andExpect(model().attribute("recommendedTeam", team))
                .andExpect(model().attribute("criterionLabels", Map.of(
                        "STUDY_TIME", "선호 학습 시간", "OLD_CODE", "OLD_CODE")));

        verify(manager).getMatchResult(31, 12, 7);
    }

    @Test
    void inaccessibleResultReturnsNotFound() throws Exception {
        when(manager.getMatchResult(32, 12, 7)).thenReturn(Optional.empty());

        mvc.perform(get(DETAIL_URI).sessionAttr(UserController.SESSION_USER, user(32)))
                .andExpect(status().isNotFound());
    }

    @Test
    void guestRedirectsToLoginWithoutLookup() throws Exception {
        mvc.perform(get(DETAIL_URI))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/login"));

        verifyNoInteractions(manager);
    }

    @Test
    void databaseErrorReturnsInternalServerErrorWithoutSqlDetails() throws Exception {
        when(manager.getMatchResult(31, 12, 7)).thenThrow(new SQLException("internal details"));

        mvc.perform(get(DETAIL_URI).sessionAttr(UserController.SESSION_USER, user(31)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(""));
    }

    private User user(int memberId) {
        User user = new User();
        user.setUserId(memberId);
        return user;
    }
}
