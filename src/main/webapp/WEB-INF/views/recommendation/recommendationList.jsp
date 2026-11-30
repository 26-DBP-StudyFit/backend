<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="나의 FiT 찾기"/>
  <jsp:param name="active" value="match"/>
</jsp:include>
<fmt:setLocale value="ko_KR" scope="page"/>

<div class="page-head"><h1>나의 FiT 찾기</h1></div>

<c:if test="${not empty errorMessage}">
  <p role="alert"><c:out value="${errorMessage}"/></p>
</c:if>
<c:if test="${not empty message}">
  <p role="status"><c:out value="${message}"/></p>
</c:if>

<c:if test="${not loadFailed}">
  <c:choose>
    <c:when test="${empty studyType}">
      <p>추천을 받으려면 스터디 타입 검사를 완료해 주세요.</p>
      <a class="btn" href="${ctx}/profile/survey">검사하기</a>
    </c:when>
    <c:otherwise>
      <form class="card" method="post" action="${ctx}/recommendations/teams">
        <div>My Study Type <b><c:out value="${studyType.typeName}"/></b></div>
        <label class="check">
          <input type="checkbox" name="activityHistoryApplied" value="true" checked>
          내 활동 기록 반영하기
        </label>
        <div>
          <button class="btn" type="submit">${empty recommendation ? '추천 받기' : '새로 추천 받기'}</button>
        </div>
      </form>
    </c:otherwise>
  </c:choose>

  <c:forEach var="row" items="${recommendedTeams}">
    <c:set var="result" value="${row.result}"/>
    <section class="card row-card">
      <span class="rank"><c:out value="${result.matchRank}"/></span>
      <div class="col grow">
        <b><c:out value="${row.title}"/></b>
        <div class="sub-text">
          <c:out value="${row.category}"/> · <c:out value="${dayKo[row.studyDay]}" default="${row.studyDay}"/>
          <c:out value="${row.startTime}"/>~<c:out value="${row.endTime}"/> · <c:out value="${row.regionName}"/>
        </div>
      </div>
      <span class="score"><fmt:formatNumber value="${result.totalScore}" maxFractionDigits="2"/>%</span>
      <a class="btn outline" href="${ctx}/recommendations/${result.recommendationId}/teams/${result.teamId}">추천 근거</a>
    </section>
  </c:forEach>

  <c:if test="${not empty recommendation and empty recommendedTeams and empty message}">
    <p>저장된 추천에 표시할 팀이 없어요.</p>
  </c:if>
</c:if>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
