package com.DBP.StudyFit.exception;


 // 변경할 수 없는 상태의 일정을 수정·삭제하려 할 때 던진다 (진행 중·종료된 일정).
 // Controller 에서 HTTP 409 로 처리한다.
public class ScheduleChangeNotAllowedException extends RuntimeException {

    public ScheduleChangeNotAllowedException(String message) {
        super(message);
    }
}