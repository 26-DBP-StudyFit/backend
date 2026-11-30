package com.DBP.StudyFit.controller;

import com.DBP.StudyFit.domain.User;
import com.DBP.StudyFit.manager.TeamBookmarkManager;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;
import java.net.URISyntaxException;

@Controller
public class TeamBookmarkController {

    private static final String SESSION_USER = "loginUser";
    private static final String LOGIN_REDIRECT = "redirect:/user/login";

    private final TeamBookmarkManager teamBookmarkManager;

    public TeamBookmarkController(TeamBookmarkManager teamBookmarkManager) {
        this.teamBookmarkManager = teamBookmarkManager;
    }

    // 찜 추가
    @PostMapping("/teams/{teamId}/bookmark")
    public String addBookmark(@PathVariable int teamId,
                              @SessionAttribute(name = SESSION_USER, required = false) User user,
                              @RequestHeader(value = "Referer", required = false) String referer,
                              RedirectAttributes ra) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        try {
            teamBookmarkManager.addBookmark(teamId, user.getUserId());
            ra.addFlashAttribute("message", "찜 목록에 추가했어요.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "처리 중 오류가 발생했습니다.");
        }

        String redirectPath = "/teams";
        if (referer != null && !referer.isBlank()) {
            try {
                URI uri = new URI(referer);
                String path = uri.getPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    String query = uri.getRawQuery();
                    redirectPath = (query == null) ? path : path + "?" + query;
                }
            } catch (URISyntaxException e) {
                // 파싱 실패하면 /teams 유지함
            }
        }

        // 찜 버튼이 여러 개 있어서 버튼 누른 페이지로 리다이렉션 되게 함
        return "redirect:" + redirectPath;
    }

    // 찜 해제
    @PostMapping("/teams/{teamId}/bookmark/delete")
    public String removeBookmark(@PathVariable int teamId,
                                 @SessionAttribute(name = SESSION_USER, required = false) User user,
                                 @RequestHeader(value = "Referer", required = false) String referer,
                                 HttpServletRequest request,
                                 RedirectAttributes ra) {
        if (user == null) return LOGIN_REDIRECT;

        try {
            teamBookmarkManager.removeBookmark(teamId, user.getUserId());
            ra.addFlashAttribute("message", "찜을 해제했어요.");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", "처리 중 오류가 발생했습니다.");
        }

        if (referer != null) {
            try {
                URI uri = new URI(referer);
                if ((request.getContextPath() + "/teams").equals(uri.getPath())) {
                    String query = uri.getRawQuery();
                    return query == null ? "redirect:/teams" : "redirect:/teams?" + query;
                }
            } catch (URISyntaxException e) {
                // 파싱 실패 시 찜 목록으로 돌아감
            }
        }
        return "redirect:/my/bookmarks";
    }

    // 나의 찜 핏 목록
    @GetMapping("/my/bookmarks")
    public String myBookmarks(@SessionAttribute(name = SESSION_USER, required = false) User user,
                              Model model) {
        if (user == null) {
            return LOGIN_REDIRECT;
        }

        model.addAttribute("bookmarks", teamBookmarkManager.getMyBookmarks(user.getUserId()));
        return "bookmark/list";
    }
}
