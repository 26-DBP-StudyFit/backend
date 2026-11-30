<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<c:set var="isEdit" value="${mode eq 'EDIT'}"/>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="${isEdit ? '팀 일정 수정' : '팀 일정 등록'}"/>
  <jsp:param name="active" value="home"/>
  <jsp:param name="size" value="narrow"/>
</jsp:include>

<c:set var="tid" value="${teamId}"/>

<div class="page-head">
  <a class="back" href="${ctx}/schedule/list?teamId=${tid}"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>돌아가기</a>
  <h1>${isEdit ? '팀 일정 수정' : '팀 일정 등록'}</h1>
  <span class="chip soft">팀장</span>
</div>

<c:if test="${isEdit}"><div class="alert" role="note">수정 모드: 선택한 일정의 기존 값을 불러와 보여줘요. 진행 중이거나 종료된 일정은 수정할 수 없어요.</div></c:if>

<form class="form-card" method="post" action="${ctx}/schedule/${isEdit ? 'update' : 'create'}">
  <c:choose>
    <c:when test="${isEdit}"><input type="hidden" name="scheduleId" value="${schedule.teamScheduleId}"></c:when>
    <c:otherwise><input type="hidden" name="teamId" value="${tid}"></c:otherwise>
  </c:choose>

  <div class="field">
    <label for="t1">제목</label>
    <input id="t1" name="title" type="text" placeholder="예) 정기 스터디" value="<c:out value='${schedule.title}'/>" required>
  </div>

  <div class="form-grid">
    <div class="field">
      <label for="t2">일정 유형</label>
      <select id="t2" name="scheduleType">
        <c:forEach var="o" items="${scheduleTypes}">
          <option value="${o.name()}" ${schedule.scheduleType.toString() eq o.name() ? 'selected' : ''}><c:out value="${o.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="t3">반복 규칙 <span class="opt" id="recOpt">(선택)</span></label>
      <select id="t3" name="recurrenceRule">
        <c:forEach var="o" items="${fn:split(':반복 없음,WEEKLY:매주,BIWEEKLY:격주,MONTHLY:매월', ',')}">
          <c:set var="v" value="${fn:substringBefore(o, ':')}"/>
          <option value="${v}" ${schedule.recurrenceRule eq v ? 'selected' : ''}>${fn:substringAfter(o, ':')}</option>
        </c:forEach>
      </select>
      <div class="hint" id="recHint"></div>
    </div>
  </div>

  <div class="form-grid">
    <div class="field">
      <label for="t4">시작 일시</label>
      <input id="t4" name="startAt" type="datetime-local" value="${fn:substring(form.startAt, 0, 16)}" required>
    </div>
    <div class="field">
      <label for="t5">종료 일시</label>
      <input id="t5" name="endAt" type="datetime-local" value="${fn:substring(form.endAt, 0, 16)}" required>
    </div>
  </div>

  <div class="field">
    <label for="t6">장소</label>
    <input id="t6" name="location" type="text" placeholder="예) 도서관 스터디룸 · 온라인 링크" value="<c:out value='${schedule.location}'/>">
  </div>

  <div class="btn-row end">
    <a class="btn outline" href="${ctx}/schedule/list?teamId=${tid}">취소</a>
    <button type="submit" class="btn">저장</button>
  </div>
</form>

<script>
  document.querySelector('form.form-card').addEventListener('submit', function (e) {
    var a = this.startAt.value, b = this.endAt.value;
    if (a && b && a >= b) { e.preventDefault(); alert('종료 일시가 시작 일시보다 늦어야 해요.'); }
  });
</script>

<script>
  (function () {
    var type = document.getElementById('t2');
    var rec = document.getElementById('t3');
    var opt = document.getElementById('recOpt');
    var hint = document.getElementById('recHint');
    var none = rec.querySelector('option[value=""]');
    function sync() {
      var t = type.value;
      rec.disabled = (t === 'AD_HOC');
      rec.required = (t === 'REGULAR');
      if (none) { none.hidden = (t === 'REGULAR'); none.disabled = (t === 'REGULAR'); }
      if (t === 'AD_HOC') {
        rec.value = '';
        opt.textContent = '';
        hint.textContent = '수시 일정에는 반복 규칙을 입력할 수 없어요.';
      } else if (t === 'REGULAR') {
        if (rec.value === '') { rec.value = 'WEEKLY'; }
        opt.textContent = '(필수)';
        hint.textContent = '정기 일정은 반복 규칙을 입력해야 해요.';
      } else {
        opt.textContent = '(선택)';
        hint.textContent = '';
      }
    }
    type.addEventListener('change', sync);
    sync();
  })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
