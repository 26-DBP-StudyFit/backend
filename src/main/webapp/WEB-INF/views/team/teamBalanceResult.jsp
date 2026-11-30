<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀 균형 분석 결과"/>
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
  <h1>팀 균형 분석 결과</h1>
  <span class="chip"><c:out value="${team.title}"/></span>
</div>

<section class="card row-card">
  <div class="col grow">
    <h2 class="card-title">종합 균형 점수</h2>
    <div>
      현재 팀
      <c:choose>
        <c:when test="${empty balanceResult.currentScore}">판정 보류</c:when>
        <c:otherwise><b><fmt:formatNumber value="${balanceResult.currentScore}"
                                         maxFractionDigits="2"/>점</b></c:otherwise>
      </c:choose>
    </div>
    <c:if test="${hasCandidate}">
      <div>
        <c:out value="${candidate.memberName}"/> 님 합류 후
        <c:choose>
          <c:when test="${empty balanceResult.balanceScore}">판정 보류</c:when>
          <c:otherwise><b><fmt:formatNumber value="${balanceResult.balanceScore}"
                                           maxFractionDigits="2"/>점</b></c:otherwise>
        </c:choose>
      </div>
    </c:if>
  </div>
  <span class="chip soft">${hasCandidate ? '후보 포함 분석' : '현재 팀만 분석'}</span>
</section>

<section class="card">
  <h2 class="card-title">설문 응답 분포</h2>
  <p class="sub-text">대면·비대면 선호는 분포에만 표시합니다.</p>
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
              <c:if test="${not empty distribution.changeDescription}">
                <div class="sub-text"><c:out value="${distribution.changeDescription}"/></div>
              </c:if>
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
  <h2 class="card-title">항목별 균형 점수</h2>
  <p class="sub-text">선택지별 인원이 고르게 분포할수록 점수가 높습니다. 유효 응답이 2건 이상인 설문 항목을 사용합니다.</p>
  <div style="overflow-x:auto">
    <table style="width:100%;text-align:left;border-spacing:12px">
      <thead>
        <tr>
          <th scope="col">평가 항목</th>
          <th scope="col">현재 팀</th>
          <c:if test="${hasCandidate}"><th scope="col">후보 합류 후</th></c:if>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="item" items="${balanceItems}">
          <tr>
            <th scope="row">
              <c:out value="${item.criterion.label}"/>
              <div class="sub-text"><c:out value="${item.criterion.description}"/></div>
            </th>
            <c:forEach var="columnIndex" begin="0" end="${hasCandidate ? 1 : 0}">
              <c:set var="score" value="${columnIndex eq 0 ? item.current : item.after}"/>
              <td>
                <c:if test="${not empty score.value}">
                  <fmt:formatNumber value="${score.value}" maxFractionDigits="2"/>점
                </c:if>
                <span class="chip ${score.judgment eq '균형' ? 'soft' : 'dashed'}">
                  <c:out value="${score.judgment}"/>
                </span>
              </td>
            </c:forEach>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
</section>

<div class="row between">
  <a class="btn outline" href="${formUrl}">다시 분석</a>
  <c:if test="${hasCandidate}">
    <a class="btn" href="${ctx}/teams/${team.teamId}/applications/${candidate.applicationId}">
      신청 승인하러 가기
    </a>
  </c:if>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
