<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="내 활동 점수"/>
  <jsp:param name="active" value="home"/>
</jsp:include>

<div class="page-head">
  <a class="back" href="${ctx}/teams/${teamId}"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>돌아가기</a>
  <h1>내 활동 점수</h1>
</div>

<div class="grid3">
  <section class="card">
    <div class="sub-text">내 출석률</div>
    <c:choose>
      <c:when test="${not empty metrics.attendanceRate}">
        <fmt:formatNumber var="ar" value="${metrics.attendanceRate * 100}" maxFractionDigits="0"/>
        <div class="score">${ar}%</div>
        <div class="bar"><i style="width:${ar > 100 ? 100 : ar}%"></i></div>
        <div class="sub-text" style="font-size:14px">출석 기록 ${metrics.attendanceRecordCount}건 (지각은 0.5회로 계산)</div>
      </c:when>
      <c:otherwise>
        <div class="score" style="color:var(--muted)">미집계</div><div class="bar"></div>
        <div class="sub-text" style="font-size:14px">출석 기록이 아직 없어요</div>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="card">
    <div class="sub-text">목표 달성률</div>
    <c:choose>
      <c:when test="${not empty metrics.goalAchievementRate}">
        <fmt:formatNumber var="gr" value="${metrics.goalAchievementRate * 100}" maxFractionDigits="0"/>
        <div class="score">${gr}%</div>
        <div class="bar"><i style="width:${gr > 100 ? 100 : gr}%"></i></div>
        <div class="sub-text" style="font-size:14px">전체 ${metrics.goalTotalCount}개 중 ${metrics.goalAchievedCount}개 달성</div>
      </c:when>
      <c:otherwise>
        <div class="score" style="color:var(--muted)">미집계</div><div class="bar"></div>
        <div class="sub-text" style="font-size:14px">등록된 목표가 없어요</div>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="card">
    <div class="sub-text">활동 점수</div>
    <c:choose>
      <c:when test="${not empty metrics.activityScore}">
        <fmt:formatNumber var="sc" value="${metrics.activityScore}" maxFractionDigits="0"/>
        <div class="score">${sc}점</div>
        <div class="bar"><i style="width:${sc > 100 ? 100 : sc}%"></i></div>
      </c:when>
      <c:otherwise><div class="score" style="color:var(--muted)">미집계</div><div class="bar"></div></c:otherwise>
    </c:choose>
    <div class="sub-text" style="font-size:14px">출석률과 목표 달성률로 계산해요</div>
  </section>
</div>

<div class="sub-text" style="font-size:14px">출석률·목표 달성률·활동 점수 3가지 지표만 보여줘요. 계산할 수 없는 지표는 0점이 아니라 미집계로 보여요.</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
