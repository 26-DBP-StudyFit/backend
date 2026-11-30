<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀 구성 균형 분석"/>
</jsp:include>

<div class="page-head">
  <h1>팀 구성 균형 분석</h1>
  <span class="chip"><c:out value="${team.title}"/></span>
  <span class="chip soft">팀장 전용</span>
</div>

<form method="post" action="${ctx}/leader/teams/${team.teamId}/balance">
  <div class="split">
    <section class="card" style="flex:0 1 340px">
      <h2 class="card-title">현재 팀원 <span class="sub-text">${fn:length(members)}명</span></h2>
      <c:forEach var="member" items="${members}">
        <c:set var="type" value="${memberTypes[member.memberId]}"/>
        <div class="row" style="gap:10px;flex-wrap:nowrap">
          <div class="avatar" aria-hidden="true"></div>
          <div class="col" style="gap:0;flex:1">
            <span><c:out value="${member.user.name}"/></span>
            <span class="sub-text">
              <c:out value="${type.typeName}" default="학습 유형 미등록"/>
              <c:if test="${not empty type}">(<c:out value="${type.typeCode}"/>)</c:if>
            </span>
          </div>
          <c:if test="${member.leader}"><span class="chip">팀장</span></c:if>
        </div>
      </c:forEach>
    </section>

    <fieldset class="card grow">
      <legend class="sr-only">후보 선택</legend>
      <h2 class="card-title">후보 선택 (선택 사항)</h2>
      <div class="col" style="gap:8px">
        <label class="choice">
          <input type="radio" name="candidateId" value="" ${empty candidateId ? 'checked' : ''}>
          <span class="box">
            <span class="radio"></span><span><b>현재 팀만 분석</b></span>
          </span>
        </label>
        <c:forEach var="candidate" items="${candidates}">
          <label class="choice">
            <input type="radio" name="candidateId" value="${candidate.userId}"
                   ${candidateId eq candidate.userId ? 'checked' : ''}>
            <span class="box">
              <span class="radio"></span>
              <span>
                <b><c:out value="${candidate.memberName}"/></b>
                <small><c:out value="${candidate.studyTypeName}" default="학습 유형 미등록"/></small>
              </span>
            </span>
          </label>
        </c:forEach>
        <c:if test="${empty candidates}">
          <p class="sub-text">대기 중인 가입 신청자가 없습니다.</p>
        </c:if>
      </div>
      <div class="btn-row end"><button type="submit" class="btn">분석하기</button></div>
    </fieldset>
  </div>
</form>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
