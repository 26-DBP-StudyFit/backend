<%--
  GET /leader/teams/{teamId}/candidates/{candidateId}/match
  모델: applicationId, candidateId, candidateName, studyProfile(선택), team,
        matchPercent(선택), criterionScores, criterionReasons, candidateActivityMetrics(선택)
--%>
<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀원 후보 적합도"/>
</jsp:include>

<c:set var="backUrl" value="${ctx}/teams/${team.teamId}/applications/${applicationId}"/>

<div class="page-head">
  <a class="back" href="${backUrl}"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>돌아가기</a>
  <h1>팀원 후보 적합도</h1>
  <span class="chip">팀장 전용</span>
</div>

<section class="card row-card" style="gap:20px">
  <div class="avatar lg" aria-hidden="true"></div>
  <div class="col grow" style="gap:4px;flex:1 1 240px">
    <b style="font-size:18px"><c:out value="${candidateName}"/></b>
    <div class="sub-text">
      <c:if test="${not empty studyProfile.studyType}">
        <c:out value="${studyProfile.studyType.typeName}"/>
        (<c:out value="${studyProfile.studyType.typeCode}"/>) ·
      </c:if>
      <c:out value="${team.title}"/> 팀 가입 후보
    </div>
  </div>
  <div class="col" style="gap:2px;align-items:flex-end">
    <span class="sub-text">전체 FiT 일치도</span>
    <c:choose>
      <c:when test="${matchPercent ne null}"><span class="score">${matchPercent}%</span></c:when>
      <c:otherwise><span class="sub-text">비교할 데이터가 없습니다.</span></c:otherwise>
    </c:choose>
  </div>
</section>

<c:if test="${not empty criterionScores
              and (fn:length(criterionScores) gt 1 or criterionScores[0].criterionCode ne 'ACTIVITY_HISTORY')}">
  <section class="card">
    <div class="card-title">항목별 적합도</div>
    <div>
      <c:forEach var="criterion" items="${criterionScores}">
        <c:set var="code" value="${criterion.criterionCode}"/>
        <c:if test="${code ne 'ACTIVITY_HISTORY'}">
          <div class="crit">
            <div class="name"><c:out value="${critKo[code]}" default="${code}"/></div>
            <div>
              <div class="bar"><i style="width:${criterion.score}%"></i></div>
              <c:if test="${not empty criterionReasons[code]}">
                <div class="note"><c:out value="${criterionReasons[code]}"/></div>
              </c:if>
            </div>
            <div class="pct"><fmt:formatNumber value="${criterion.score}" maxFractionDigits="2"/>%</div>
          </div>
        </c:if>
      </c:forEach>
    </div>
  </section>
</c:if>

<c:if test="${candidateActivityMetrics.attendanceRate ne null
              or candidateActivityMetrics.goalAchievementRate ne null
              or candidateActivityMetrics.activityScore ne null}">
  <fmt:setLocale value="ko_KR" scope="page"/>
  <section class="card">
    <div class="card-title">후보 활동 지표</div>
    <c:if test="${candidateActivityMetrics.attendanceRate ne null}">
      <div class="kv">
        <span>출석률</span>
        <span><fmt:formatNumber value="${candidateActivityMetrics.attendanceRate}" type="percent" maxFractionDigits="2"/></span>
      </div>
    </c:if>
    <c:if test="${candidateActivityMetrics.goalAchievementRate ne null}">
      <div class="kv">
        <span>목표 달성률</span>
        <span><fmt:formatNumber value="${candidateActivityMetrics.goalAchievementRate}" type="percent" maxFractionDigits="2"/></span>
      </div>
    </c:if>
    <c:if test="${candidateActivityMetrics.activityScore ne null}">
      <div class="kv">
        <span>활동 점수</span>
        <span><fmt:formatNumber value="${candidateActivityMetrics.activityScore}" maxFractionDigits="2"/>점</span>
      </div>
    </c:if>
  </section>
</c:if>

<div class="row between">
  <a class="btn outline" href="${backUrl}">신청 상세로</a>
  <a class="btn" href="${ctx}/leader/teams/${team.teamId}/balance/form?candidateId=${candidateId}">팀 균형 분석하기</a>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
