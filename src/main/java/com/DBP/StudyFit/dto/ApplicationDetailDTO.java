package com.DBP.StudyFit.dto;

import com.DBP.StudyFit.domain.JoinApplicationStatus;
import java.time.LocalDateTime;

// 가입 신청 목록/상세 공통 DTO (설계서: ApplicationDetailDto)
public class ApplicationDetailDTO {
    private int applicationId;
    private JoinApplicationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    // 팀 정보 (신청자 화면용)
    private int teamId;
    private String teamTitle;

    // 신청자 정보 (팀장 화면용)
    private int userId;
    private String memberName;
    private String studyTypeName;

    public ApplicationDetailDTO() {}

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public JoinApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(JoinApplicationStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public int getTeamId() {
        return teamId;
    }

    public void setTeamId(int teamId) {
        this.teamId = teamId;
    }

    public String getTeamTitle() {
        return teamTitle;
    }

    public void setTeamTitle(String teamTitle) {
        this.teamTitle = teamTitle;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getMemberName() {
        return memberName;
    }

    public void setMemberName(String memberName) {
        this.memberName = memberName;
    }

    public String getStudyTypeName() {
        return studyTypeName;
    }

    public void setStudyTypeName(String studyTypeName) {
        this.studyTypeName = studyTypeName;
    }
}