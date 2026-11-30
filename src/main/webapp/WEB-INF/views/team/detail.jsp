<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="${isMember ? '팀 홈' : '팀 상세'}"/>
  <jsp:param name="active" value="${isMember ? 'home' : 'explore'}"/>
</jsp:include>

<c:set var="leaderFlag" value="${isLeader}"/>
<c:if test="${empty isLeader and isMember}">
  <c:forEach var="m" items="${members}">
    <c:if test="${m.memberId eq sessionScope.loginUser.userId and m.role.toString() eq 'LEADER'}"><c:set var="leaderFlag" value="${true}"/></c:if>
  </c:forEach>
</c:if>
<c:set var="cnt" value="${empty memberCount ? fn:length(members) : memberCount}"/>

<section class="row between" style="gap:16px">
  <div class="row" style="gap:10px">
    <h1><c:out value="${team.title}"/></h1>
    <span class="chip"><c:out value="${catKo[team.studyCategory.name()]}" default="${team.studyCategory}"/></span>
    <span class="chip soft"><c:if test="${not empty team.studyDay}">${dayKo[team.studyDay.name()]} · </c:if>${fn:substring(team.preferredStartTime, 0, 5)}~${fn:substring(team.preferredEndTime, 0, 5)}</span>
  </div>
  <div class="btn-row">
    <c:if test="${isMember}">
      <a class="btn outline sm" href="${ctx}/schedule/list?teamId=${team.teamId}">팀 일정</a>
      <a class="btn outline sm" href="${ctx}/goal/list?teamId=${team.teamId}">목표</a>
      <a class="btn outline sm" href="${ctx}/availability/edit?teamId=${team.teamId}">내 가능 시간</a>
      <a class="btn outline sm" href="${ctx}/availability/common?teamId=${team.teamId}">공통 시간</a>
      <a class="btn outline sm" href="${ctx}/activity/score?teamId=${team.teamId}">활동 점수</a>
    </c:if>
    <c:if test="${leaderFlag}">
      <a class="btn outline sm" href="${ctx}/teams/${team.teamId}/applications">가입 신청</a>
      <a class="btn outline sm" href="${ctx}/leader/teams/${team.teamId}/balance/form">팀 균형 분석</a>
    </c:if>
    <c:if test="${not isMember}">
      <c:set var="saved" value="${not empty bookmarkedTeamIds[team.teamId]}"/>
      <form class="inline" method="post" action="${ctx}/teams/${team.teamId}/bookmark"><button type="submit" class="btn ${saved ? '' : 'outline'} sm" aria-pressed="${saved}" ${saved ? 'disabled' : ''}><svg width="18" height="18" viewBox="0 0 24 24" fill="${saved ? 'currentColor' : 'none'}" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path d="M6 3h12v18l-6-4-6 4z"/></svg>${saved ? '찜함' : '찜 신청'}</button></form>
      <form class="inline" method="post" action="${ctx}/teams/${team.teamId}/applications">
        <button type="submit" class="btn sm" ${full ? 'disabled' : ''}>${full ? '모집 마감' : '팀 가입 하기'}</button>
      </form>
    </c:if>
  </div>
</section>

<c:choose>
  <c:when test="${isMember}">
    <div class="split">
      <div class="grow">
        <section class="card">
          <div class="card-title">팀 캘린더</div>
          <div id="cal"></div>
          <ul id="cal-events" hidden>
            <c:forEach var="s" items="${schedules}">
              <li data-date="${fn:substring(s.startAt, 0, 10)}"><c:out value="${s.title}"/></li>
            </c:forEach>
          </ul>
        </section>

        <section class="card" style="gap:4px">
          <div class="card-title">게시판</div>
          <c:choose>
            <c:when test="${empty posts}"><div class="sub-text" style="padding:8px 0">아직 게시글이 없어요.</div></c:when>
            <c:otherwise>
              <c:forEach var="p" items="${posts}">
                <div class="kv"><span style="color:var(--text)"><c:out value="${p.title}"/></span><span class="sub-text" style="font-weight:400"><c:out value="${p.authorName}"/> · ${fn:substring(p.createdAt, 5, 10)}</span></div>
              </c:forEach>
            </c:otherwise>
          </c:choose>
        </section>
      </div>

      <aside class="side">
        <section class="card" style="gap:4px">
          <div class="card-title">팀 체크리스트
            <a class="icon-btn" href="${ctx}/goal/list?teamId=${team.teamId}&scope=TEAM" aria-label="체크리스트 추가"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg></a>
          </div>
          <c:choose>
            <c:when test="${empty goals}"><div class="sub-text">할 일 항목이 없어요.</div></c:when>
            <c:otherwise>
              <c:forEach var="g" items="${goals}">
                <c:set var="done" value="${g.status.toString() eq 'COMPLETED'}"/>
                <form method="post" action="${ctx}/goal/achievement">
                  <input type="hidden" name="goalId" value="${g.goalId}">
                  <input type="hidden" name="achieved" value="${!done}">
                  <button type="submit" aria-pressed="${done}" class="check" style="width:100%;border:0;background:transparent;font:inherit;text-align:left;${done ? 'color:var(--muted);text-decoration:line-through' : ''}">
                    <input type="checkbox" tabindex="-1" onclick="return false" ${done ? 'checked' : ''}><c:out value="${g.title}"/>
                  </button>
                </form>
              </c:forEach>
            </c:otherwise>
          </c:choose>
        </section>

        <section class="card">
          <div class="card-title">팀원 <span class="sub-text" style="font-weight:400">${cnt} / ${team.recruitCount}명</span></div>
          <c:forEach var="m" items="${members}">
            <div class="row" style="gap:10px">
              <div class="avatar" aria-hidden="true"></div>
              <div style="flex:1"><c:out value="${m.user.name}"/></div>
              <c:if test="${m.role.toString() eq 'LEADER'}"><span class="chip">팀장</span></c:if>
            </div>
          </c:forEach>
        </section>

        <c:if test="${leaderFlag}">
          <section class="card">
            <div class="card-title">팀원 가입 승인 <a class="link" style="font-weight:400;font-size:14px" href="${ctx}/teams/${team.teamId}/applications">전체 보기</a></div>
            <c:choose>
              <c:when test="${empty applications}"><div class="sub-text">대기 중인 가입 신청이 없어요.</div></c:when>
              <c:otherwise>
                <c:forEach var="a" items="${applications}">
                  <div class="col" style="gap:8px">
                    <a href="${ctx}/teams/${a.teamId}/applications/${a.applicationId}"><c:out value="${a.memberName}"/> 님의 가입 신청</a>
                    <div class="btn-row">
                      <form class="inline" method="post" action="${ctx}/teams/${a.teamId}/applications/${a.applicationId}/approve"><button type="submit" class="btn sm">수락</button></form>
                      <form class="inline" method="post" action="${ctx}/teams/${a.teamId}/applications/${a.applicationId}/reject"><button type="submit" class="btn gray sm">거절</button></form>
                    </div>
                  </div>
                </c:forEach>
              </c:otherwise>
            </c:choose>
          </section>
        </c:if>
      </aside>
    </div>

    <script src="${ctx}/js/calendar.js"></script>
    <script>StudyFitCalendar.init('cal', 'cal-events', { chips: true });</script>
  </c:when>

  <c:otherwise>
    <div class="split">
      <section class="card grow" style="gap:20px">
        <div class="col" style="gap:0">
          <div class="kv"><span>팀 소개</span><span style="font-weight:400;text-align:left;flex:1;margin-left:24px"><c:out value="${team.description}"/></span></div>
          <div class="kv"><span>활동 지역</span><span><c:out value="${team.regionCode.displayName}"/></span></div>
          <div class="kv"><span>선호 요일</span><span><c:out value="${dayFullKo[team.studyDay.name()]}" default="-"/></span></div>
          <div class="kv"><span>선호 시간대</span><span>${fn:substring(team.preferredStartTime, 0, 5)} ~ ${fn:substring(team.preferredEndTime, 0, 5)}</span></div>
          <div class="kv"><span>필요한 온도</span><span>${team.temperature}°C 이상</span></div>
          <div class="kv"><span>모집 인원</span><span>${cnt} / ${team.recruitCount}명</span></div>
        </div>
      </section>

      <aside class="side">
        <div class="card">
          <div class="card-title">팀원 정보 <span class="sub-text" style="font-weight:400">${cnt} / ${team.recruitCount}명</span></div>
          <c:choose>
            <c:when test="${empty members}"><div class="sub-text">표시할 팀원이 없어요.</div></c:when>
            <c:otherwise>
              <c:forEach var="m" items="${members}">
                <div class="row" style="gap:10px">
                  <div class="avatar" aria-hidden="true"></div>
                  <div style="flex:1"><c:out value="${m.user.name}"/></div>
                  <c:if test="${m.role.toString() eq 'LEADER'}"><span class="chip">팀장</span></c:if>
                </div>
              </c:forEach>
            </c:otherwise>
          </c:choose>
        </div>
      </aside>
    </div>
  </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
