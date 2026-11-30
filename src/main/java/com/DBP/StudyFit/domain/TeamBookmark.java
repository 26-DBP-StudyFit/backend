package com.DBP.StudyFit.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 찜(북마크) 도메인. team_bookmark 테이블의 한 행을 나타낸다.
 * PK는 (team_id, member_id) 복합키이다.
 */
public class TeamBookmark {
    // ===== 컬럼 =====
    private int teamId;               // team_id (PK, FK -> team)
    private int memberId;             // member_id (PK, FK -> member)
    private LocalDateTime createdAt;  // created_at

    // ===== JOIN 결과로 채워지는 연관 객체 =====
    private Team team;                // 찜 목록 화면에 보여줄 팀 정보

    public TeamBookmark() {
    }

    public TeamBookmark(int teamId, int memberId, LocalDateTime createdAt) {
        this.teamId = teamId;
        this.memberId = memberId;
        this.createdAt = createdAt;
    }

    public int getTeamId() {
        return teamId;
    }

    public void setTeamId(int teamId) {
        this.teamId = teamId;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }
}