<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="추천 근거 확인"/>
  <jsp:param name="active" value="match"/>
</jsp:include>
<fmt:setLocale value="ko_KR" scope="page"/>

<div class="page-head"><h1>추천 근거 확인</h1></div>
<section class="card row-card">
  <div class="col grow">
    <b><c:out value="${recommendedTeam.title}"/></b>
    <div class="sub-text">추천 <c:out value="${matchResult.matchRank}"/>위</div>
  </div>
  <span class="score"><fmt:formatNumber value="${matchResult.totalScore}" maxFractionDigits="2"/>%</span>
</section>

<section class="card">
  <div class="card-title">항목별 근거</div>
  <c:forEach var="item" items="${criterionScores}">
    <div class="crit">
      <div class="name"><c:out value="${criterionLabels[item.criterionCode]}"/></div>
      <div class="bar"><i style="width:${item.score}%"></i></div>
      <div class="pct"><fmt:formatNumber value="${item.score}" maxFractionDigits="2"/>%</div>
    </div>
  </c:forEach>
</section>

<div class="row between">
  <a class="btn outline" href="${ctx}/recommendations/teams/form">추천 목록으로</a>
  <a class="btn" href="${ctx}/teams/${matchResult.teamId}">팀 상세 보기</a>
</div>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
