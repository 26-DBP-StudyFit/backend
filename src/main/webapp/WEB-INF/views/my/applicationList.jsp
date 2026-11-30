<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="내 가입 신청"/>
</jsp:include>

<h1>내 가입 신청</h1>
<div class="sub-text">내가 보낸 가입 신청과 처리 결과를 볼 수 있어요.</div>

<c:choose>
  <c:when test="${empty applications}"><div class="card empty"><c:out value="${empty message ? '신청 내역이 없습니다.' : message}"/></div></c:when>
  <c:otherwise>
    <div class="col">
      <c:forEach var="a" items="${applications}">
        <c:set var="stt" value="${a.status.toString()}"/>
        <div class="card row-card">
          <div class="col grow" style="gap:2px;flex:1 1 240px;min-width:0">
            <a href="${ctx}/teams/${a.teamId}" style="font-weight:700"><c:out value="${a.teamTitle}"/></a>
            <div class="sub-text" style="font-size:14px">
              신청일 ${fn:replace(fn:substring(a.createdAt, 0, 10), '-', '.')} ·
              <c:choose>
                <c:when test="${empty a.processedAt}">처리 전</c:when>
                <c:otherwise>처리일 ${fn:replace(fn:substring(a.processedAt, 0, 10), '-', '.')}</c:otherwise>
              </c:choose>
            </div>
          </div>
          <span class="chip ${stt eq 'PENDING' ? 'dashed' : (stt eq 'APPROVED' ? '' : 'soft')}"><c:out value="${appStatusKo[stt]}" default="${stt}"/></span>
          <c:if test="${stt eq 'APPROVED'}"><a class="btn outline sm" href="${ctx}/teams/${a.teamId}">팀 홈 가기</a></c:if>
        </div>
      </c:forEach>
    </div>
  </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
