<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="가입 신청 목록"/>
</jsp:include>

<div class="page-head">
  <a class="back" href="${ctx}/teams/${teamId}"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>돌아가기</a>
  <h1>가입 신청 목록</h1>
  <span class="chip soft">팀장</span>
</div>
<div class="sub-text">처리 대기 중인 가입 신청이에요. 신청을 선택하면 신청자의 정보를 보고 승인·거절할 수 있어요.</div>

<c:choose>
  <c:when test="${empty applications}"><div class="card empty">대기 중인 신청이 없어요.</div></c:when>
  <c:otherwise>
    <div class="col">
      <c:forEach var="a" items="${applications}">
        <div class="card row-card">
          <div class="avatar" aria-hidden="true"></div>
          <div class="col grow" style="gap:2px;flex:1 1 240px;min-width:0">
            <span style="font-weight:700"><c:out value="${a.memberName}"/></span>
            <div class="sub-text" style="font-size:14px"><c:out value="${empty a.studyTypeName ? '검사 안 함' : a.studyTypeName}"/></div>
          </div>
          <span class="sub-text" style="font-size:14px">신청일 ${fn:replace(fn:substring(a.createdAt, 0, 10), '-', '.')}</span>
          <a class="btn outline sm" href="${ctx}/teams/${a.teamId}/applications/${a.applicationId}">상세 보기</a>
        </div>
      </c:forEach>
    </div>
  </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
