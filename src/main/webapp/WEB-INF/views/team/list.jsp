<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀 살펴보기"/>
  <jsp:param name="active" value="explore"/>
</jsp:include>

<h1>팀 살펴보기</h1>

<form id="teamSearch" method="get" action="${ctx}/teams"></form>

<div class="col" style="gap:20px">
  <div class="search">
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#4A5578" stroke-width="2" stroke-linecap="round" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M21 21l-5-5"/></svg>
    <label for="q" class="sr-only">팀 검색</label>
    <input id="q" name="keyword" type="search" form="teamSearch" placeholder="팀 이름, 분야, 지역으로 검색" value="<c:out value='${keyword}'/>">
  </div>

  <div class="split">
    <aside class="card" style="flex:0 1 240px;gap:20px">
      <fieldset>
        <legend>분야</legend>
        <label class="check"><input type="radio" name="category" form="teamSearch" value="" ${empty category ? 'checked' : ''} onchange="this.form.submit()">전체</label>
        <c:forEach var="c" items="${categories}">
          <label class="check"><input type="radio" name="category" form="teamSearch" value="${c.name()}" ${category eq c.name() ? 'checked' : ''} onchange="this.form.submit()"><c:out value="${catKo[c.name()]}" default="${c}"/></label>
        </c:forEach>
      </fieldset>
      <div class="field">
        <label for="rg">활동 지역</label>
        <select id="rg" name="region" form="teamSearch" onchange="this.form.submit()">
          <option value="">전체</option>
          <c:forEach var="r" items="${regions}">
            <option value="${r.name()}" ${region eq r.name() ? 'selected' : ''}><c:out value="${r.displayName}"/></option>
          </c:forEach>
        </select>
      </div>
      <label class="check"><input type="checkbox" name="recruitingOnly" form="teamSearch" value="true" ${recruitingOnly ? 'checked' : ''} onchange="this.form.submit()">모집 중인 팀만</label>
    </aside>

    <section class="grow" style="gap:12px">
      <c:choose>
        <c:when test="${empty teams}"><div class="card empty">조건에 맞는 팀이 없어요. 검색 조건을 바꿔보세요.</div></c:when>
        <c:otherwise>
          <c:forEach var="team" items="${teams}">
            <c:set var="cnt" value="${empty memberCounts[team.teamId] ? 0 : memberCounts[team.teamId]}"/>
            <div class="card row-card">
              <div class="col" style="gap:6px;flex:1 1 220px;min-width:0">
                <a href="${ctx}/teams/${team.teamId}" style="font-size:17px;font-weight:700"><c:out value="${team.title}"/></a>
                <div class="row" style="gap:6px">
                  <span class="chip"><c:out value="${catKo[team.studyCategory.name()]}" default="${team.studyCategory}"/></span>
                  <span class="chip soft"><c:out value="${team.regionCode.displayName}"/></span>
                </div>
                <div class="sub-text">
                  <c:if test="${not empty team.studyDay}">${dayKo[team.studyDay.name()]} · </c:if>${fn:substring(team.preferredStartTime, 0, 5)}~${fn:substring(team.preferredEndTime, 0, 5)} · 필요한 온도 ${team.temperature}°C · 팀원 ${cnt} / ${team.recruitCount}명
                </div>
              </div>
              <c:set var="saved" value="${not empty bookmarkedTeamIds[team.teamId]}"/>
              <form class="inline" method="post" action="${ctx}/teams/${team.teamId}/bookmark">
                <button type="submit" class="btn ${saved ? '' : 'outline'}" aria-pressed="${saved}" ${saved ? 'disabled' : ''}><svg width="18" height="18" viewBox="0 0 24 24" fill="${saved ? 'currentColor' : 'none'}" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path d="M6 3h12v18l-6-4-6 4z"/></svg>${saved ? '찜함' : '찜 신청'}</button>
              </form>
            </div>
          </c:forEach>
        </c:otherwise>
      </c:choose>
    </section>
  </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
