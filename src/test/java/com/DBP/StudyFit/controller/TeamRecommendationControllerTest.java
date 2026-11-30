package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.RecommendationManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class TeamRecommendationControllerTest {
    private static final String FORM_PATH = "/recommendations/teams/form";

    private final RecommendationManager manager = mock(RecommendationManager.class);
    private final User user = new User();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        user.setUserId(7);
        mvc = MockMvcBuilders.standaloneSetup(new TeamRecommendationController(manager)).build();
    }

    @Test
    void getReadsOnlyTheSessionMembersLatestRecommendation() throws Exception {
        when(manager.latestPage(7)).thenReturn(new RecommendationManager.Page(null, null, List.of()));

        mvc.perform(get(FORM_PATH).sessionAttr(UserController.SESSION_USER, user)
                        .param("memberId", "99"))
                .andExpect(status().isOk())
                .andExpect(view().name("recommendation/recommendationList"))
                .andExpect(model().attribute("recommendedTeams", List.of()));

        verify(manager).latestPage(7);
        verifyNoMoreInteractions(manager);
    }

    @Test
    void postUsesSessionMemberAndRedirectsToGet() throws Exception {
        when(manager.recommendTeams(7, true)).thenReturn(RecommendationManager.Outcome.SAVED);

        mvc.perform(post("/recommendations/teams").sessionAttr(UserController.SESSION_USER, user)
                        .param("memberId", "99")
                        .param("activityHistoryApplied", "true"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl(FORM_PATH));

        verify(manager).recommendTeams(7, true);
        verifyNoMoreInteractions(manager);
    }

    @Test
    void postWithNoMatchesCarriesNoticeToTheRedirectedGet() throws Exception {
        when(manager.recommendTeams(7, false)).thenReturn(RecommendationManager.Outcome.NO_MATCHES);
        when(manager.latestPage(7)).thenReturn(new RecommendationManager.Page(null, null, List.of()));

        MvcResult redirect = mvc.perform(post("/recommendations/teams")
                        .sessionAttr(UserController.SESSION_USER, user))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl(FORM_PATH))
                .andExpect(flash().attribute("message", "지금 추천할 수 있는 팀이 없어요."))
                .andReturn();

        mvc.perform(get(FORM_PATH).sessionAttr(UserController.SESSION_USER, user)
                        .flashAttrs(redirect.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("message", "지금 추천할 수 있는 팀이 없어요."));
    }
}
