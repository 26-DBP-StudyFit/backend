package com.DBP.StudyFit.domain;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

public class Team {
    private int teamId;
    private String title;
    private RegionCode regionCode;
    private StudyCategory studyCategory;
    private int recruitCount;
    private DayOfWeek studyDay;
    private LocalTime preferredStartTime;
    private LocalTime preferredEndTime;
    private LocalDateTime createdAt;
    private String description;
    private Double temperature;

    // 기본 생성자
    public Team() {
    }

    // 전체 필드를 받는 생성자


    public Team(int teamId, String title, RegionCode regionCode, StudyCategory studyCategory,
                int recruitCount, DayOfWeek studyDay, LocalTime preferredStartTime, LocalTime preferredEndTime,
                LocalDateTime createdAt, String description, Double temperature) {
        this.teamId = teamId;
        this.title = title;
        this.regionCode = regionCode;
        this.studyCategory = studyCategory;
        this.recruitCount = recruitCount;
        this.studyDay = studyDay;
        this.preferredStartTime = preferredStartTime;
        this.preferredEndTime = preferredEndTime;
        this.createdAt = createdAt;
        this.description = description;
        this.temperature = temperature;
    }

    public int getTeamId() {
        return teamId;
    }

    public void setTeamId(int teamId) {
        this.teamId = teamId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public RegionCode getRegionCode() {
        return regionCode;
    }

    public void setRegionCode(RegionCode regionCode) {
        this.regionCode = regionCode;
    }

    public StudyCategory getStudyCategory() {
        return studyCategory;
    }

    public void setStudyCategory(StudyCategory studyCategory) {
        this.studyCategory = studyCategory;
    }

    public int getRecruitCount() {
        return recruitCount;
    }

    public void setRecruitCount(int recruitCount) {
        this.recruitCount = recruitCount;
    }

    public DayOfWeek getStudyDay() {
        return studyDay;
    }

    public void setStudyDay(DayOfWeek studyDay) {
        this.studyDay = studyDay;
    }

    public LocalTime getPreferredStartTime() {
        return preferredStartTime;
    }

    public void setPreferredStartTime(LocalTime preferredStartTime) {
        this.preferredStartTime = preferredStartTime;
    }

    public LocalTime getPreferredEndTime() {
        return preferredEndTime;
    }

    public void setPreferredEndTime(LocalTime preferredEndTime) {
        this.preferredEndTime = preferredEndTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }
}
