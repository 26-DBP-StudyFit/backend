package com.DBP.StudyFit.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 목표 생성 폼 (FR-D-04). 목록 화면(goalList.jsp)의 생성 폼 입력값을 담는다.
 * 팀 ID, 목표 범위(scope)는 별도 요청 파라미터로 받고, 소유자는 받지 않는다 (세션의 로그인 사용자만 사용).
 * 입력 오류가 나면 이 객체를 그대로 다시 화면에 전달해 입력값을 유지한다.
 */
public class GoalForm {
    private String title;
    private String description;

    // <input type="date"> 는 yyyy-MM-dd 로 보내므로 형식을 지정한다.
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueDate;

    public GoalForm() {
    }

    public GoalForm(String title, String description, LocalDate dueDate) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }
}