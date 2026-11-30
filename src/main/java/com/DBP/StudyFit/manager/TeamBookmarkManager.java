package com.DBP.StudyFit.manager;

import com.DBP.StudyFit.dao.TeamBookmarkDAO;
import com.DBP.StudyFit.dao.TeamDAO;
import com.DBP.StudyFit.domain.TeamBookmark;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamBookmarkManager {

    private final TeamBookmarkDAO teamBookmarkDAO;
    private final TeamDAO teamDAO;

    public TeamBookmarkManager(TeamBookmarkDAO teamBookmarkDAO, TeamDAO teamDAO) {
        this.teamBookmarkDAO = teamBookmarkDAO;
        this.teamDAO = teamDAO;
    }

    // 찜 추가 (팀 살펴보기, 팀 상세, 추천 결과의 "찜 신청" 버튼)
    public void addBookmark(int teamId, int userId) {
        if (teamDAO.findTeamById(teamId) == null)
            throw new IllegalStateException("존재하지 않는 팀입니다.");

        if (teamBookmarkDAO.existsBookmark(teamId, userId))
            throw new IllegalStateException("이미 찜한 팀입니다.");

        if (teamBookmarkDAO.addBookmark(teamId, userId) == 0)
            throw new RuntimeException("찜 추가 실패");
    }

    // 찜 해제 (나의 찜 핏 화면의 북마크 아이콘)
    public void removeBookmark(int teamId, int userId) {
        if (teamBookmarkDAO.deleteBookmark(teamId, userId) == 0)
            throw new IllegalStateException("찜하지 않은 팀입니다.");
    }

    // 나의 찜 핏 목록 (최근 찜한 순)
    public List<TeamBookmark> getMyBookmarks(int userId) {
        return teamBookmarkDAO.findBookmarksByMemberId(userId);
    }
}