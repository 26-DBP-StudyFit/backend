<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀 성향 분석 결과"/>
</jsp:include>

<c:set var="team" value="${balanceResult.team}"/>
<c:set var="candidate" value="${balanceResult.candidate}"/>
<c:set var="hasCandidate" value="${not empty candidate}"/>
<c:choose>
  <c:when test="${hasCandidate}">
    <c:url var="formUrl" value="/leader/teams/${team.teamId}/balance/form">
      <c:param name="candidateId" value="${candidate.userId}"/>
    </c:url>
  </c:when>
  <c:otherwise>
    <c:url var="formUrl" value="/leader/teams/${team.teamId}/balance/form"/>
  </c:otherwise>
</c:choose>

<div class="page-head">
  <a class="back" href="${formUrl}">돌아가기</a>
  <h1>팀 성향 분석 결과</h1>
  <span class="chip"><c:out value="${team.title}"/></span>
</div>

<c:if test="${hasCandidate}">
  <section class="card row-card">
    <div class="col grow">
      <h2 class="card-title">후보 FiT 일치도</h2>
      <div><c:out value="${candidate.memberName}"/></div>
      <p class="sub-text">후보를 현재 팀과 비교한 결과예요. 출석과 목표 기록으로 활동 점수를 계산할 수 있으면 함께 반영합니다.</p>
    </div>
    <c:choose>
      <c:when test="${balanceResult.candidateFitPercent ne null}">
        <span class="score">${balanceResult.candidateFitPercent}%</span>
      </c:when>
      <c:otherwise><span class="sub-text">비교할 데이터가 없습니다.</span></c:otherwise>
    </c:choose>
  </section>
</c:if>

<section class="card">
  <h2 class="card-title">설문 응답 분포</h2>
  <div style="overflow-x:auto">
    <table style="width:100%;text-align:left;border-spacing:12px">
      <thead>
        <tr>
          <th scope="col">설문 항목</th>
          <th scope="col">현재 팀 (${balanceResult.memberCount}명)</th>
          <c:if test="${hasCandidate}">
            <th scope="col">후보 합류 후 (${balanceResult.memberCount + 1}명)</th>
          </c:if>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="distribution" items="${balanceResult.distributions}">
          <tr>
            <th scope="row">
              <c:out value="${distribution.label}"/>
            </th>
            <c:forEach var="columnIndex" begin="0" end="${hasCandidate ? 1 : 0}">
              <c:set var="distributionColumn"
                     value="${columnIndex eq 0 ? distribution.current : distribution.after}"/>
              <td>
                <div aria-hidden="true"
                     style="display:flex;gap:1px;height:8px;overflow:hidden;border-radius:4px;background:var(--soft)">
                  <c:forEach var="option" items="${distributionColumn.counts}" varStatus="position">
                    <c:if test="${option.count gt 0}">
                      <span style="flex:${option.count} 1 0%;background:${position.first ? 'var(--primary)' : position.last ? 'var(--bar)' : 'var(--field)'}"></span>
                    </c:if>
                  </c:forEach>
                </div>
                <div class="sub-text">
                  <c:forEach var="option" items="${distributionColumn.counts}" varStatus="position">
                    <c:if test="${not position.first}"> · </c:if>
                    <c:out value="${option.label}"/> ${option.count}명
                  </c:forEach>
                  <c:if test="${distributionColumn.missing gt 0}">
                    · 미응답·미분류 ${distributionColumn.missing}명
                  </c:if>
                </div>
              </td>
            </c:forEach>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
</section>

<section class="card">
  <h2 class="card-title">결과 해설</h2>
  <c:if test="${hasCandidate}">
    <p class="sub-text">설문 응답을 바탕으로 함께하기 좋은 운영 방식과 합류 전에 맞춰볼 점을 정리했어요.</p>
    <c:if test="${not empty team.regionCode and team.regionCode.name() eq 'ONLINE'}">
      <p class="sub-text">온라인 모집 팀의 활동 방식 점수는 후보 응답과 팀의 비대면 모집 조건을 비교해요.</p>
    </c:if>
  </c:if>
  <dl class="team-analysis-explanations">
    <c:forEach var="distribution" items="${balanceResult.distributions}">
      <div class="item">
        <dt><b><c:out value="${distribution.label}"/></b></dt>
        <dd class="sub-text"><c:out value="${distribution.explanation}"/></dd>
      </div>
    </c:forEach>
  </dl>
</section>

<div class="row between">
  <a class="btn outline" href="${formUrl}">다시 분석</a>
  <c:if test="${hasCandidate}">
    <a class="btn" href="${ctx}/teams/${team.teamId}/applications/${candidate.applicationId}">
      가입 신청 상세 보기
    </a>
  </c:if>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
